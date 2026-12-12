package studio.photoai.worker.protocol;

import com.fasterxml.jackson.core.*;
import com.fasterxml.jackson.databind.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;

public final class Frames {
    public static final int MAX_BYTES=1024*1024;
    public static final ObjectMapper JSON=new ObjectMapper(JsonFactory.builder()
        .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
        .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(16).maxStringLength(MAX_BYTES).maxNumberLength(32).build()).build())
        .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private Frames(){}
    public static JsonNode read(InputStream input) throws IOException {
        var bytes=new ByteArrayOutputStream(512);int next;
        while((next=input.read())!=-1 && next!='\n') {
            if(bytes.size()>=MAX_BYTES)throw new IOException("FRAME_TOO_LARGE");
            bytes.write(next);
        }
        if(next==-1 && bytes.size()==0)return null;
        if(next==-1)throw new IOException("INCOMPLETE_FRAME");
        String text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes.toByteArray())).toString();
        JsonNode node=JSON.readTree(text);
        if(node==null || !node.isObject())throw new IOException("INVALID_FRAME");
        return node;
    }
    public static void write(OutputStream output,Object response) throws IOException {
        byte[] bytes=JSON.writeValueAsBytes(response);
        if(bytes.length>MAX_BYTES)throw new IOException("RESPONSE_TOO_LARGE");
        output.write(bytes);output.write('\n');output.flush();
    }
}
