package studio.photoai.worker.protocol;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;

public final class WorkerProtocol {
    public interface Session extends AutoCloseable {
        Object execute(String type,JsonNode payload) throws Exception;
        @Override void close() throws Exception;
    }
    @FunctionalInterface public interface OpenSession {Session open(UUID owner) throws Exception;}
    private final OpenSession open;
    private final Clock clock;
    public WorkerProtocol(OpenSession open){this(open,Clock.systemUTC());}
    public WorkerProtocol(OpenSession open,Clock clock){this.open=open;this.clock=clock;}
    public void run(InputStream input,OutputStream output) throws IOException {
        String secret=null,instance=UUID.randomUUID().toString(),owner=null;
        Instant expires=null;Session session=null;
        try {
            JsonNode message;
            while((message=Frames.read(input))!=null) {
                String request=null;
                try {
                    request=uuid(text(message,"requestId")).toString();
                    if(message.path("protocolVersion").asInt(-1)!=1 || !message.path("protocolVersion").isIntegralNumber())throw new IOException("INCOMPATIBLE_PROTOCOL");
                    String type=text(message,"type");
                    if(secret==null) {
                        fields(message,"protocolVersion","requestId","type","ownerId","nonce","secret");
                        if(!type.equals("handshake"))throw new IOException("HANDSHAKE_REQUIRED");
                        String proposed=text(message,"secret");
                        if(!proposed.matches("[0-9a-f]{64}"))throw new IOException("INVALID_HANDSHAKE");
                        String account=uuid(text(message,"ownerId")).toString();String nonce=uuid(text(message,"nonce")).toString();
                        session=open.open(UUID.fromString(account));
                        owner=account;secret=proposed;expires=clock.instant().plus(Duration.ofHours(8));
                        Frames.write(output,response(request,instance,true,Map.of("nonce",nonce,"ownerId",owner,"sessionHours",8),null));
                        continue;
                    }
                    fields(message,"protocolVersion","requestId","type","ownerId","instanceId","secret","payload");
                    if(!clock.instant().isBefore(expires))throw new IOException("SESSION_EXPIRED");
                    if(!instance.equals(text(message,"instanceId")) || !owner.equals(text(message,"ownerId"))
                        || !MessageDigest.isEqual(secret.getBytes(StandardCharsets.US_ASCII),text(message,"secret").getBytes(StandardCharsets.US_ASCII)))throw new IOException("DENIED");
                    JsonNode payload=message.get("payload");
                    if(payload==null || !payload.isObject())throw new IOException("INVALID_REQUEST");
                    if(type.equals("close")) {
                        fields(payload);Frames.write(output,response(request,instance,true,Map.of("closed",true),null));break;
                    }
                    Object result=session.execute(type,payload);
                    Frames.write(output,response(request,instance,true,result,null));
                } catch(Exception failure) {
                    String code=safeCode(failure);
                    Frames.write(output,response(request,instance,false,null,code));
                    if(code.equals("SESSION_EXPIRED"))break;
                }
            }
        } finally {if(session!=null)try{session.close();}catch(Exception ignored){/* no private exception text */}}
    }
    private static Map<String,Object> response(String request,String instance,boolean success,Object result,String error) {
        var response=new LinkedHashMap<String,Object>();response.put("protocolVersion",1);response.put("requestId",request);
        response.put("instanceId",instance);response.put("ok",success);
        if(success)response.put("result",result);else response.put("error",error);return response;
    }
    public static void fields(JsonNode node,String...allowed) throws IOException {
        var names=new HashSet<String>();node.fieldNames().forEachRemaining(names::add);
        if(!names.equals(Set.of(allowed)))throw new IOException("INVALID_REQUEST");
    }
    public static String text(JsonNode node,String key) throws IOException {
        JsonNode value=node.get(key);if(value==null || !value.isTextual())throw new IOException("INVALID_REQUEST");return value.textValue();
    }
    public static UUID uuid(String value) throws IOException {
        try{UUID result=UUID.fromString(value);if(!result.toString().equals(value))throw new IllegalArgumentException();return result;}
        catch(IllegalArgumentException invalid){throw new IOException("INVALID_REQUEST");}
    }
    public static String safeCode(Exception exception) {
        String code=exception.getMessage();
        return exception instanceof IOException && code!=null && code.matches("[A-Z_]{3,64}")?code:"OPERATION_FAILED";
    }
}
