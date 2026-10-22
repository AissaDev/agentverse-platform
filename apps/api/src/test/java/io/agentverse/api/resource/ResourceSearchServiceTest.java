package io.agentverse.api.resource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class ResourceSearchServiceTest {
    @Autowired
    private ResourceSearchService searchService;

    @Test
    void searchesByNameAndReturnsCapabilities() {
        ResourcePage result = searchService.search("research", null, null, 0, 10);

        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.content()).singleElement().satisfies(resource -> {
            assertThat(resource.name()).isEqualTo("Test Research Agent");
            assertThat(resource.resourceType()).isEqualTo("A2A_AGENT");
            assertThat(resource.capabilities())
                    .containsExactly("documentation search", "summarization");
        });
    }

    @Test
    void filtersByResourceTypeAndProtocol() {
        ResourcePage result = searchService.search(null, "a2a_agent", "a2a", 0, 10);

        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.content()).extracting(ResourceRecord::slug)
                .containsExactly("test-agent");
    }

    @Test
    void returnsEmptyPageWhenNothingMatches() {
        ResourcePage result = searchService.search("nothing-matches", null, null, 0, 10);

        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isZero();
        assertThat(result.totalPages()).isZero();
    }

    @Test
    void rejectsInvalidPagination() {
        assertThatThrownBy(() -> searchService.search(null, null, null, -1, 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> searchService.search(null, null, null, 0, 101))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
