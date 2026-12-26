package com.vetassist;

import com.vetassist.controller.GuestHealthCaseController;
import com.vetassist.dto.*;
import com.vetassist.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GuestGateTest {
    private final GuestHealthCaseService service=mock(GuestHealthCaseService.class);
    private final GuestHealthCaseController controller=new GuestHealthCaseController(service,new EmergencyDetector());
    private GuestAssessmentRequest details(String text) {
        return new GuestAssessmentRequest(new AssessmentRequest("Cow","","",null,"UNKNOWN",List.of(),text,"UNKNOWN",
                "UNKNOWN","UNKNOWN",null,null,null,null,null),false);
    }
    @Test void firstVisitSetsOnlyAnOpaqueNonAuthorizingMarkerAndAnotherNormalCheckRequiresLogin() {
        var req=new MockHttpServletRequest();req.setSecure(true);
        var res=new MockHttpServletResponse();
        var first=details("Synthetic cough");
        when(service.create(first.assessment(),false,req.getRemoteAddr(),null)).thenReturn(Map.of("emergency",false));
        assertEquals(201,controller.create(first,req,res,null,null,null).getStatusCode().value());
        String cookie=res.getHeader("Set-Cookie");
        assertTrue(cookie.contains("HttpOnly")&&cookie.contains("Secure")&&cookie.contains("Max-Age=86400"));
        assertEquals(428,controller.create(details("Reduced appetite"),req,res,"1",null,null).getStatusCode().value());
        verify(service,times(1)).create(any(),anyBoolean(),anyString(),isNull());
    }
    @Test void previousGuestAlwaysHasEmergencyAccessInBothLanguages() {
        for(String text: List.of("Severe abdominal swelling","తీవ్రమైన పొట్ట ఉబ్బరం")) {
            var req=new MockHttpServletRequest();var res=new MockHttpServletResponse();
            var report=details(text);
            when(service.create(report.assessment(),false,req.getRemoteAddr(),null)).thenReturn(Map.of("emergency",true));
            assertEquals(201,controller.create(report,req,res,"1",null,null).getStatusCode().value());
            assertNull(res.getHeader("Set-Cookie"));
        }
    }
}
