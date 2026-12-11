package studio.photoai;

import java.time.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import studio.photoai.authentication.infrastructure.RequestLimitFilter;
import static org.assertj.core.api.Assertions.*;

class RequestLimitTest {
    @Test void limitsRequestsWithoutTrustingForwardedHeaders() throws Exception {
        var filter=new RequestLimitFilter(Clock.fixed(Instant.parse("2026-12-10T00:00:00Z"),ZoneOffset.UTC),2);
        var accepted=new AtomicInteger();
        for(int index=0;index<3;index++) {
            var request=new MockHttpServletRequest("GET","/api/v1/settings");
            request.addHeader("X-Forwarded-For","changed-"+index);
            var response=new MockHttpServletResponse();
            filter.doFilter(request,response,(req,res)->accepted.incrementAndGet());
            if(index==2) {assertThat(response.getStatus()).isEqualTo(429); assertThat(response.getHeader("Retry-After")).isEqualTo("60");}
        }
        assertThat(accepted.get()).isEqualTo(2);
    }
}

