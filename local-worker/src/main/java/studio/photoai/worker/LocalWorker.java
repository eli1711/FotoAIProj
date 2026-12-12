package studio.photoai.worker;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import studio.photoai.worker.catalog.*;
import studio.photoai.worker.files.SourceGrants;
import studio.photoai.worker.files.SourceSnapshot;
import studio.photoai.worker.jobs.ImportJobs;
import studio.photoai.worker.protocol.WorkerProtocol;
import static studio.photoai.worker.protocol.WorkerProtocol.*;

public final class LocalWorker implements WorkerProtocol.Session {
    private final LocalCatalog catalog;
    private final SourceGrants grants=new SourceGrants();
    private final ThumbnailCache cache;private final ImportJobs jobs;
    public LocalWorker(Path directory,UUID owner) throws Exception{
        catalog=new LocalCatalog(directory,owner);
        try{cache=new ThumbnailCache(catalog);jobs=new ImportJobs(catalog,grants,cache);}
        catch(Exception failure){catalog.close();throw failure;}
    }
    @Override public Object execute(String type,JsonNode payload) throws Exception {
        return switch(type) {
            case "capabilities" -> {fields(payload);yield Map.of("formats",List.of("JPEG","PNG","TIFF"),"maxBytes",256L*1024*1024,
                "maxPixels",64_000_000,"maxDimension",32768,"maxFrameBytes",1024*1024,"maxQueuedInMemory",256,"maxImportItems",100000,"decoderSeconds",60,"decoderHeapMiB",768);}
            case "registerSelection" -> {
                fields(payload,"path");var grant=grants.register(text(payload,"path"));AssetLinks.registerRoot(catalog,grant);
                yield Map.of("grantId",grant.id(),"kind",grant.directory()?"DIRECTORY":"FILE");
            }
            case "revokeSelection" -> {
                fields(payload,"grantId");UUID id=uuid(text(payload,"grantId"));grants.revoke(id);
                jobs.revoke(id);yield Map.of("revoked",true);
            }
            case "startImport" -> {
                fields(payload,"projectId","grantIds");UUID project=uuid(text(payload,"projectId"));
                var selected=payload.get("grantIds");if(!selected.isArray()||selected.isEmpty()||selected.size()>256)throw new IOException("INVALID_SELECTION");
                var roots=new ArrayList<UUID>();for(var value:selected){if(!value.isTextual())throw new IOException("INVALID_SELECTION");roots.add(uuid(value.asText()));}
                yield Map.of("importId",jobs.start(project,roots));
            }
            case "importStatus" -> {
                fields(payload,"importId","after","limit");
                yield ImportQueries.page(catalog,uuid(text(payload,"importId")),number(payload,"after",0,Long.MAX_VALUE),
                    (int)number(payload,"limit",1,100));
            }
            case "listImports" -> {
                fields(payload);yield catalog.read("select id,project_id as projectId,status,remote_completed as remoteCompleted from imports order by created_at desc limit 100");
            }
            case "cancelImport" -> {fields(payload,"importId");jobs.cancel(uuid(text(payload,"importId")));yield Map.of("cancelled",true);}
            case "thumbnail" -> {
                fields(payload,"assetId","offset");UUID asset=uuid(text(payload,"assetId"));int offset=(int)number(payload,"offset",0,2*1024*1024);
                var rows=catalog.read("select content_hash from assets where id=?",asset);if(rows.isEmpty())throw new IOException("ASSET_NOT_FOUND");
                byte[] bytes=cache.read((String)rows.getFirst().get("content_hash"));if(offset>bytes.length)throw new IOException("INVALID_OFFSET");
                int end=Math.min(bytes.length,offset+65536);yield Map.of("data",Base64.getEncoder().encodeToString(Arrays.copyOfRange(bytes,offset,end)),"nextOffset",end,"totalBytes",bytes.length);
            }
            case "linkAsset" -> {
                fields(payload,"assetId","grantId");var grant=grants.require(uuid(text(payload,"grantId")));
                if(grant.directory())throw new IOException("SELECT_FILE_REQUIRED");
                try(var snapshot=SourceSnapshot.create(grants,grant.id(),grant.path().toString(),catalog.directory().resolve("snapshots"),256L*1024*1024)) {
                    AssetLinks.link(catalog,uuid(text(payload,"assetId")),grant,grant.path(),snapshot);
                }
                yield Map.of("linked",true);
            }
            case "pendingMetadata" -> {
                fields(payload,"importId");UUID id=uuid(text(payload,"importId"));
                yield catalog.read("select operation_id as operationId,payload_json as payload,status,error_code as errorCode from metadata_outbox where import_id=? and status<>'CONFIRMED' order by rowid limit 100",id);
            }
            case "metadataResult" -> {
                fields(payload,"operationId","photoId","errorCode","duplicate");UUID operation=uuid(text(payload,"operationId"));
                var rows=catalog.read("select i.asset_id,m.project_id,i.status from import_items i join imports m on m.id=i.import_id where i.id=?",operation);
                if(rows.isEmpty())throw new IOException("ITEM_NOT_FOUND");var row=rows.getFirst();
                if(payload.get("photoId").isNull()) {
                    String error=text(payload,"errorCode");if(!error.matches("[A-Z_]{3,64}"))throw new IOException("INVALID_REQUEST");
                    catalog.write("update metadata_outbox set status='BLOCKED',error_code=? where operation_id=? and status<>'CONFIRMED'",error,operation);
                } else {
                    UUID photo=uuid(text(payload,"photoId"));if(!payload.path("duplicate").isBoolean()||!payload.get("errorCode").isNull())throw new IOException("INVALID_REQUEST");
                    catalog.atomic(()->{
                        catalog.write("update metadata_outbox set status='CONFIRMED',photo_id=?,error_code=null where operation_id=?",photo,operation);
                        catalog.write("update import_items set photo_id=?,status=? where id=?",photo,payload.path("duplicate").asBoolean()||row.get("status").equals("DUPLICATE")?"DUPLICATE":"CONFIRMED",operation);
                        catalog.write("insert into photo_bindings(project_id,photo_id,asset_id) values(?,?,?) on conflict do nothing",row.get("project_id"),photo,row.get("asset_id"));return null;
                    });
                }
                yield Map.of("recorded",true);
            }
            case "remoteImportState" -> {
                fields(payload,"importId","completed");UUID id=uuid(text(payload,"importId"));if(!payload.path("completed").isBoolean())throw new IOException("INVALID_REQUEST");
                catalog.write("update imports set remote_started=1,remote_completed=? where id=?",payload.path("completed").asBoolean()?1:0,id);yield Map.of("recorded",true);
            }
            default -> throw new IOException("UNSUPPORTED_COMMAND");
        };
    }
    private static long number(JsonNode node,String field,long minimum,long maximum) throws IOException {
        var value=node.get(field);if(value==null||!value.isIntegralNumber()||!value.canConvertToLong())throw new IOException("INVALID_REQUEST");
        long result=value.longValue();if(result<minimum||result>maximum)throw new IOException("INVALID_REQUEST");return result;
    }
    @Override public void close() throws Exception {try{jobs.close();}finally{grants.revokeAll();catalog.close();}}
}
