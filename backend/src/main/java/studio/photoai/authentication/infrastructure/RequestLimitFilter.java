package studio.photoai.authentication.infrastructure;

import java.io.IOException;
import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.web.filter.OncePerRequestFilter;

/** Single-instance safety limit; production ingress must also enforce a distributed limit. */
public final class RequestLimitFilter extends OncePerRequestFilter {
    private record Window(long minute, int count) {}
    private final ConcurrentHashMap<String,Window> windows = new ConcurrentHashMap<>();
    private final Clock clock;
    private final int limit;
    public RequestLimitFilter(Clock clock, int limit) { this.clock=clock; this.limit=limit; }
    @Override
    protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)
            throws ServletException,IOException {
        if (!request.getRequestURI().startsWith("/api/")) { chain.doFilter(request,response); return; }
        if (request.getContentLengthLong()>16384) { response.sendError(413); return; }
        long minute=clock.instant().getEpochSecond()/60;
        // Bound bookkeeping even under untrusted address cardinality. Never trust X-Forwarded-For here.
        if(windows.size()>=10000) {
            windows.entrySet().removeIf(entry->entry.getValue().minute()!=minute);
            if(!windows.containsKey(request.getRemoteAddr()) && windows.size()>=10000) {
                limited(response); return;
            }
        }
        var window=windows.compute(request.getRemoteAddr(),(key,old)->
            old==null || old.minute()!=minute ? new Window(minute,1) : new Window(minute,Math.min(limit+1,old.count()+1)));
        if(window.count()>limit) { limited(response); return; }
        chain.doFilter(request,response);
    }
    private void limited(HttpServletResponse response) throws IOException {
        response.setStatus(429); response.setHeader("Retry-After","60");
        response.setContentType("application/problem+json");
        response.getWriter().write("{\"title\":\"Request limit exceeded\",\"status\":429}");
    }
}

