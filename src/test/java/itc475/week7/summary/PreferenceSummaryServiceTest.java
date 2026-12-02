package itc475.week7.summary;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;

import itc475.week7.config.StadiumProperties;
import itc475.week7.preference.PreferenceRepository;

class PreferenceSummaryServiceTest {

    private final Map<String, Long> preferredCounts = new HashMap<>();
    private PreferenceSummaryService preferenceSummaryService;
    private StadiumProperties stadiumProperties;

    @BeforeEach
    void setUp() throws IOException {
        var sources = new YamlPropertySourceLoader()
                .load("stadium", new ClassPathResource("stadium-config.yml"));
        stadiumProperties = new Binder(ConfigurationPropertySources.from(sources))
                .bind("stadium", StadiumProperties.class).get();

        PreferenceRepository repository = (PreferenceRepository) Proxy.newProxyInstance(
                PreferenceRepository.class.getClassLoader(), new Class<?>[] { PreferenceRepository.class },
                (proxy, method, args) -> {
                    if (method.getName().equals("countByPreferredStand")) {
                        return preferredCounts.getOrDefault(args[0], 0L);
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        preferenceSummaryService = new PreferenceSummaryService(stadiumProperties, repository);
    }

    @Test
    void summaryMatchesTable1AndCapsEarningsAtAvailableSeats() {
        preferredCounts.putAll(Map.of("EAST", 2L, "WEST", 16L, "SOUTH", 2L, "NORTH", 1L));

        List<StandSummary> rows = preferenceSummaryService.getSummaries();

        assertEquals(4, rows.size());
        assertRow(rows.get(0), "East", 3, 2, "10.00", "20.00");
        assertRow(rows.get(1), "West", 3, 16, "5.00", "15.00");
        assertRow(rows.get(2), "South", 5, 2, "2.00", "4.00");
        assertRow(rows.get(3), "North", 5, 1, "2.00", "2.00");
    }

    @Test
    void summaryReadsCurrentCountsEachTime() {
        assertRow(preferenceSummaryService.getSummaries().get(0), "East", 3, 0, "10.00", "0.00");

        preferredCounts.put("EAST", 1L);

        assertRow(preferenceSummaryService.getSummaries().get(0), "East", 3, 1, "10.00", "10.00");
    }

    @Test
    void reservedSeatNumbersComeFromTheSameConfigurationFile() {
        assertEquals(List.of("E001", "E002", "E003"), stadiumProperties.getStands().get(0).getReservedSeats());
        assertEquals(List.of("W501", "W502", "W503"), stadiumProperties.getStands().get(1).getReservedSeats());
        assertEquals(List.of("S101", "S102", "S103", "S104", "S105"), stadiumProperties.getStands().get(2).getReservedSeats());
        assertEquals(List.of("N601", "N602", "N603", "N604", "N605"), stadiumProperties.getStands().get(3).getReservedSeats());
    }

    private static void assertRow(StandSummary row, String position, int available, int preferred,
                                  String price, String earnings) {
        assertEquals(position, row.standPosition());
        assertEquals(available, row.numberOfAvailableSeats());
        assertEquals(preferred, row.numberOfPreferredSeats());
        assertEquals(0, row.discountPrice().compareTo(new BigDecimal(price)));
        assertEquals(0, row.estimatedTotalEarnings().compareTo(new BigDecimal(earnings)));
    }
}
