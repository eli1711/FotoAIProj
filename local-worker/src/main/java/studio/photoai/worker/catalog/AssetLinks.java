package studio.photoai.worker.catalog;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;
import studio.photoai.worker.files.*;

public final class AssetLinks {
    private AssetLinks() {}
    public static void registerRoot(LocalCatalog catalog,SourceGrants.Grant grant) throws Exception {
        catalog.write("insert into roots(id,path,kind,volume_id,fingerprint,revoked) values(?,?,?,?,?,0) on conflict(id) do update set revoked=0",
            grant.id(),grant.path().toString(),grant.directory()?"DIRECTORY":"FILE",grant.identity().split(":",2)[0],grant.identity());
    }
    public static void link(LocalCatalog catalog,UUID assetId,SourceGrants.Grant grant,Path original,SourceSnapshot snapshot) throws Exception {
        catalog.atomic(()->{
            var asset=catalog.read("select content_hash from assets where id=?",assetId);
            if(asset.isEmpty())throw new IOException("ASSET_NOT_FOUND");
            if(!snapshot.contentHash().equals(asset.getFirst().get("content_hash")))throw new IOException("CONTENT_MISMATCH");
            snapshot.verify();registerRoot(catalog,grant);
            catalog.write("insert into asset_locations(id,asset_id,root_id,canonical_path,fingerprint) values(?,?,?,?,?) on conflict(asset_id,canonical_path) do update set root_id=excluded.root_id,fingerprint=excluded.fingerprint",
                UUID.randomUUID(),assetId,grant.id(),original.toString(),snapshot.fingerprint());
            return null;
        });
    }
}
