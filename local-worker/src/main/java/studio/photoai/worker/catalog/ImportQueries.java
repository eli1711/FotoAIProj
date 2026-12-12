package studio.photoai.worker.catalog;

import java.io.IOException;
import java.util.*;

public final class ImportQueries {
    private ImportQueries(){}
    public static Map<String,Object> page(LocalCatalog catalog,UUID importId,long after,int limit) throws Exception {
        if(after<0 || limit<1 || limit>100)throw new IOException("INVALID_PAGE");
        var imports=catalog.read("select id,project_id as projectId,status,enumeration_done as enumerationDone,error_code as errorCode,remote_started as remoteStarted,remote_completed as remoteCompleted from imports where id=?",importId);
        if(imports.isEmpty())throw new IOException("IMPORT_NOT_FOUND");
        var rows=catalog.read("select i.id,i.sequence,i.original_name as originalName,i.status,i.error_code as errorCode,i.asset_id as assetId,i.photo_id as photoId,a.format,a.width,a.height from import_items i left join assets a on a.id=i.asset_id where i.import_id=? and i.sequence>? order by i.sequence limit ?",importId,after,limit+1);
        boolean more=rows.size()>limit;var items=more?rows.subList(0,limit):rows;
        var response=new LinkedHashMap<String,Object>();response.put("import",imports.getFirst());response.put("items",items);
        response.put("nextCursor",more?((Number)items.getLast().get("sequence")).longValue():null);
        response.put("counts",catalog.read("select status,count(*) count from import_items where import_id=? group by status",importId));
        response.put("pendingMetadata",catalog.read("select count(*) count from metadata_outbox where import_id=? and status<>'CONFIRMED'",importId).getFirst().get("count"));
        return response;
    }
}
