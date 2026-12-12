package studio.photoai.worker.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import studio.photoai.engine.PhotoIngestor;
import studio.photoai.worker.files.*;

public final class IngestionRecords {
    private final LocalCatalog catalog;
    private final ThumbnailCache cache;
    private final ObjectMapper json=new ObjectMapper();
    public IngestionRecords(LocalCatalog catalog,ThumbnailCache cache){this.catalog=catalog;this.cache=cache;}
    public UUID commit(UUID itemId,SourceGrants.Grant grant,Path original,SourceSnapshot snapshot,PhotoIngestor.Result result) throws Exception {
        if(!snapshot.contentHash().equals(result.contentHash()))throw new IOException("CONTENT_MISMATCH");
        snapshot.verify();
        Path staged=cache.stage(result.thumbnail());
        try {
            return catalog.atomic(()->{
                snapshot.verify();
                var rows=catalog.read("select i.import_id,i.status,i.original_name,m.project_id from import_items i join imports m on m.id=i.import_id where i.id=?",itemId);
                if(rows.isEmpty() || !rows.getFirst().get("status").equals("READING"))throw new IOException("ITEM_NOT_READING");
                var item=rows.getFirst();
                String name=(String)item.get("original_name");
                if(name.length()>255 || name.contains("/") || name.contains("\\") || name.chars().anyMatch(Character::isISOControl))throw new IOException("INVALID_FILENAME");
                var assets=catalog.read("select id from assets where content_hash=?",result.contentHash());
                UUID asset=assets.isEmpty()?UUID.randomUUID():UUID.fromString((String)assets.getFirst().get("id"));
                catalog.write("insert into assets(id,content_hash,byte_size,format,width,height,bit_depth,metadata_json) values(?,?,?,?,?,?,?,?) on conflict(content_hash) do nothing",
                    asset,result.contentHash(),result.byteSize(),result.format(),result.width(),result.height(),result.bitDepth(),json.writeValueAsString(result.metadata()));
                boolean duplicate=!catalog.read("select photo_id from photo_bindings where project_id=? and asset_id=? limit 1",item.get("project_id"),asset).isEmpty();
                duplicate=duplicate || !catalog.read("select i.id from import_items i join imports m on m.id=i.import_id where m.project_id=? and i.asset_id=? and i.id<>? and i.status in ('SYNC_PENDING','CONFIRMED','DUPLICATE') limit 1",item.get("project_id"),asset,itemId).isEmpty();
                // Duplicates stay visible, but only an explicit link command adds another location.
                if(!duplicate)AssetLinks.link(catalog,asset,grant,original,snapshot);
                cache.confirm(result.contentHash(),staged);
                var payload=new LinkedHashMap<String,Object>();
                payload.put("assetId",asset);payload.put("originalName",name);payload.put("contentHash",result.contentHash());
                payload.put("byteSize",result.byteSize());payload.put("format",result.format());payload.put("width",result.width());
                payload.put("height",result.height());payload.put("bitDepth",result.bitDepth());payload.put("metadata",result.metadata());
                catalog.write("insert into metadata_outbox(operation_id,import_id,payload_json,status) values(?,?,?,'PENDING')",itemId,item.get("import_id"),json.writeValueAsString(payload));
                catalog.write("update import_items set asset_id=?,status=? where id=?",asset,duplicate?"DUPLICATE":"SYNC_PENDING",itemId);
                return asset;
            });
        } catch(Exception error){cache.discard(staged);throw error;}
    }
}
