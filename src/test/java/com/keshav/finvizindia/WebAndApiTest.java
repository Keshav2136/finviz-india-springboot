package com.keshav.finvizindia;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.market.yahoo-enabled=false")
class WebAndApiTest {

    @Autowired MockMvc mvc;

    @Test
    void screenerPageRenders() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Finviz India")))
                .andExpect(content().string(containsString("RELIANCE")));
    }

    @Test
    void screenerFiltersApply() throws Exception {
        mvc.perform(get("/").param("sector", "IT").param("direction", "GAINERS"))
                .andExpect(status().isOk());
        mvc.perform(get("/").param("minPrice", "500").param("maxPrice", "100"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("minPrice must not exceed maxPrice")));
    }

    @Test
    void heatmapAndDetailRender() throws Exception {
        mvc.perform(get("/heatmap")).andExpect(status().isOk())
                .andExpect(content().string(containsString("tile")));
        mvc.perform(get("/stock/RELIANCE")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Reliance Industries")));
        mvc.perform(get("/stock/NOPE")).andExpect(status().isNotFound());
    }

    @Test
    void apiEndpoints() throws Exception {
        mvc.perform(get("/healthz")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
        mvc.perform(get("/api/stocks").param("exchange", "BSE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].exchange").value("BSE"));
        mvc.perform(get("/api/stocks/RELIANCE")).andExpect(status().isOk())
                .andExpect(jsonPath("$.yahooSymbol").value("RELIANCE.NS"));
        mvc.perform(get("/api/stocks/NOPE")).andExpect(status().isNotFound());
        mvc.perform(get("/api/heatmap")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].heatClass").exists());
        mvc.perform(get("/api/stocks").param("minPrice", "500").param("maxPrice", "100"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refreshRedirectsWithNotice() throws Exception {
        mvc.perform(post("/refresh")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
        mvc.perform(post("/api/refresh")).andExpect(status().isOk())
                .andExpect(jsonPath("$.attempted").isNumber());
    }
}
