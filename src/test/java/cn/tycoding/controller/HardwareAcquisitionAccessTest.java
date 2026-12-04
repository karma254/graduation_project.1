package cn.tycoding.controller;

import cn.tycoding.entity.User;
import cn.tycoding.hardware.HardwareAcquisitionService;
import cn.tycoding.hardware.HardwareAcquisitionStore;
import cn.tycoding.interceptor.CsrfProtectionInterceptor;
import cn.tycoding.interceptor.MyInterceptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.Collections;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class HardwareAcquisitionAccessTest {
    private final HardwareAcquisitionService collector = mock(HardwareAcquisitionService.class);
    private final HardwareAcquisitionStore store = mock(HardwareAcquisitionStore.class);
    private final ObjectMapper mapper = new ObjectMapper();

    private MockMvc mvc() {
        return MockMvcBuilders.standaloneSetup(new HardwareAcquisitionController(collector, store))
                .addInterceptors(new MyInterceptor(mapper), new CsrfProtectionInterceptor(mapper)).build();
    }

    private MockHttpSession session(int role) {
        User user = new User(); user.setId(7L); user.setRole(role); user.setStatus(1);
        MockHttpSession session = new MockHttpSession(); session.setAttribute("user", user); return session;
    }

    @Test
    void loginIsRequiredAndNonAdminsCanOnlyReadMonitoringData() throws Exception {
        MockMvc mvc = mvc();
        mvc.perform(get("/api/hardware/status")).andExpect(status().isUnauthorized());
        when(collector.status()).thenReturn(Collections.singletonMap("state", "online"));
        for (int role : new int[]{2, 3, 4}) {
            MockHttpSession user = session(role);
            String token = CsrfProtectionInterceptor.token(user);
            mvc.perform(get("/api/hardware/status").session(user)).andExpect(status().isOk());
            mvc.perform(get("/api/hardware/ports").session(user)).andExpect(status().isForbidden());
            for (String action : new String[]{"start", "stop"}) {
                mvc.perform(post("/api/hardware/" + action).session(user).header("X-CSRF-Token", token))
                        .andExpect(status().isForbidden());
            }
            mvc.perform(put("/api/hardware/settings").session(user).header("X-CSRF-Token", token)
                    .contentType("application/json").content("{}"))
                    .andExpect(status().isForbidden());
        }
        verify(collector, never()).start(); verify(collector, never()).stop();
    }

    @Test
    void adminWritesRequireCsrfAndReadOnlyRequestsNeverStartCollection() throws Exception {
        MockMvc mvc = mvc(); MockHttpSession admin = session(1);
        mvc.perform(get("/api/hardware/status").session(admin)).andExpect(status().isOk());
        verify(collector, never()).start();
        mvc.perform(post("/api/hardware/start").session(admin)).andExpect(status().isForbidden());
        when(collector.start()).thenReturn(Collections.singletonMap("running", true));
        mvc.perform(post("/api/hardware/start").session(admin)
                .header("X-CSRF-Token", CsrfProtectionInterceptor.token(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.running").value(true));
        verify(collector, times(1)).start();
    }
}
