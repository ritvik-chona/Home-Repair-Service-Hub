package edu.sst.homerepairservicehub;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end checks of both modules through the HTTP layer against an in-memory H2 database.
 * Each test runs in a rolled-back transaction, so tests do not see each other's data.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class HomeRepairServiceHubApplicationTests {

    private static final String SAM = """
            {"name":"Sam Patel","email":"sam@example.test",
             "description":"Customer in North District","tags":["north-district"]}
            """;

    @Autowired
    private MockMvc mockMvc;

    // ---------- helpers ----------

    private ResultActions postJson(String url, String body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long createSam() throws Exception {
        String json = postJson("/api/profiles", SAM).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private long createTap(long ownerId) throws Exception {
        String json = postJson("/api/listings", """
                {"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base",
                 "tags":["plumbing"],"ownerId":%d}
                """.formatted(ownerId)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    // ---------- sample walkthrough ----------

    @Test
    void sampleWalkthrough() throws Exception {
        long samId = createSam();
        long tapId = createTap(samId);

        mockMvc.perform(get("/api/profiles/search").param("tag", "north-district"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(samId))
                .andExpect(jsonPath("$[0].name").value("Sam Patel"))
                .andExpect(jsonPath("$[0].email").value("sam@example.test"))
                .andExpect(jsonPath("$[0].description").value("Customer in North District"))
                .andExpect(jsonPath("$[0].tags", contains("north-district")));

        mockMvc.perform(get("/api/listings/search").param("tag", "plumbing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(tapId))
                .andExpect(jsonPath("$[0].ownerId").value(samId));

        mockMvc.perform(get("/api/listings/by-owner/{id}", samId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$[0].description").value("Kitchen tap leaks at the base"))
                .andExpect(jsonPath("$[0].tags", contains("plumbing")));
    }

    // ---------- profiles ----------

    @Test
    void profileListAndRetrieve() throws Exception {
        long id = createSam();
        mockMvc.perform(get("/api/profiles")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/profiles/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.email").value("sam@example.test"));
    }

    @Test
    void profileReplaceKeepsIdAndOverwritesEverything() throws Exception {
        long id = createSam();
        mockMvc.perform(put("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Samir Patel","email":"samir@example.test",
                         "description":"Customer in South District","tags":["south-district"]}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Samir Patel"))
                .andExpect(jsonPath("$.email").value("samir@example.test"))
                .andExpect(jsonPath("$.tags", contains("south-district")));
    }

    @Test
    void profileReplaceWithMissingFieldIs400() throws Exception {
        long id = createSam();
        mockMvc.perform(put("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Sam\",\"email\":\"sam@example.test\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void profilePatchOneFieldPreservesTheRest() throws Exception {
        long id = createSam();
        mockMvc.perform(patch("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Customer in North District, near the park\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.description").value("Customer in North District, near the park"))
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.tags", contains("north-district")));
    }

    @Test
    void profilePatchExplicitNullLeavesFieldUnchanged() throws Exception {
        long id = createSam();
        mockMvc.perform(patch("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":null,\"tags\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.tags", contains("north-district")));
    }

    @Test
    void profilePatchBlankValueIs400() throws Exception {
        long id = createSam();
        mockMvc.perform(patch("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void profileSearchIsCaseInsensitiveAndMatchesWholeTag() throws Exception {
        createSam();
        mockMvc.perform(get("/api/profiles/search").param("tag", "NORTH-District"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/profiles/search").param("tag", "north"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void profileSearchNoResultsIsEmptyArray() throws Exception {
        mockMvc.perform(get("/api/profiles/search").param("tag", "nowhere"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void profileSearchWithoutTagIs400() throws Exception {
        mockMvc.perform(get("/api/profiles/search")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/search").param("tag", " ")).andExpect(status().isBadRequest());
    }

    @Test
    void profileInvalidInputIs400() throws Exception {
        postJson("/api/profiles", "{\"name\":\"\",\"email\":\"not-an-email\",\"description\":\"x\"}")
                .andExpect(status().isBadRequest());
        postJson("/api/profiles", "{not json").andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void profileMissingIs404() throws Exception {
        mockMvc.perform(get("/api/profiles/9999"))
                .andExpect(status().isNotFound())
                .andExpect(result -> assertThat(result.getResolvedException().getMessage(), containsString("9999")));
        mockMvc.perform(patch("/api/profiles/9999").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailIs409EvenWithDifferentCase() throws Exception {
        long samId = createSam();
        postJson("/api/profiles", SAM.replace("sam@example.test", "SAM@Example.TEST"))
                .andExpect(status().isConflict());

        String alex = postJson("/api/profiles", """
                {"name":"Alex Kim","email":"alex@example.test","description":"Customer in East District"}
                """).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long alexId = ((Number) JsonPath.read(alex, "$.id")).longValue();

        mockMvc.perform(patch("/api/profiles/{id}", alexId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sam@example.test\"}"))
                .andExpect(status().isConflict());
        // Keeping your own email on PUT is not a conflict.
        mockMvc.perform(put("/api/profiles/{id}", samId).contentType(MediaType.APPLICATION_JSON).content(SAM))
                .andExpect(status().isOk());
    }

    // ---------- listings ----------

    @Test
    void listingListRetrieveReplacePatch() throws Exception {
        long samId = createSam();
        long tapId = createTap(samId);

        mockMvc.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/listings/{id}", tapId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(tapId))
                .andExpect(jsonPath("$.ownerId").value(samId));

        mockMvc.perform(put("/api/listings/{id}", tapId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Leaking kitchen tap (urgent)","description":"Tap now drips constantly",
                         "tags":["plumbing","urgent"],"ownerId":%d}
                        """.formatted(samId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(tapId))
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap (urgent)"))
                .andExpect(jsonPath("$.tags", contains("plumbing", "urgent")));

        mockMvc.perform(patch("/api/listings/{id}", tapId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Dripping kitchen tap\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Dripping kitchen tap"))
                .andExpect(jsonPath("$.description").value("Tap now drips constantly"))
                .andExpect(jsonPath("$.tags", contains("plumbing", "urgent")))
                .andExpect(jsonPath("$.ownerId").value(samId));
    }

    @Test
    void listingSearchMixedCaseAndDistinct() throws Exception {
        long samId = createSam();
        postJson("/api/listings", """
                {"title":"Broken pipe","description":"Pipe burst under sink",
                 "tags":["Plumbing","plumbing ","PLUMBING"],"ownerId":%d}
                """.formatted(samId)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.tags", contains("plumbing")));
        mockMvc.perform(get("/api/listings/search").param("tag", "PlUmBiNg"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/listings/search").param("tag", "electrical"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void listingWithUnknownOwnerIs404() throws Exception {
        postJson("/api/listings", """
                {"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","ownerId":9999}
                """).andExpect(status().isNotFound());
    }

    @Test
    void listingInvalidInputIs400() throws Exception {
        postJson("/api/listings", "{\"title\":\" \",\"description\":\"x\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void listingMissingIs404() throws Exception {
        mockMvc.perform(get("/api/listings/9999")).andExpect(status().isNotFound());
    }

    @Test
    void byOwnerForKnownOwnerWithoutListingsIsEmptyAndUnknownOwnerIs404() throws Exception {
        long samId = createSam();
        mockMvc.perform(get("/api/listings/by-owner/{id}", samId))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/listings/by-owner/9999"))
                .andExpect(status().isNotFound());
    }
}
