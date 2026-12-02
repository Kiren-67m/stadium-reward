package itc475.week7.summary;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import itc475.week7.config.StadiumProperties;

@SpringBootTest
class PreferenceSummaryServiceTest {

    @Autowired
    private PreferenceSummaryService preferenceSummaryService;

    @Autowired
    private StadiumProperties stadiumProperties;

    @Test
    void summaryMatchesTable1AndCapsEarningsAtAvailableSeats() {
        List<StandSummary> rows = preferenceSummaryService.getSummaries();

        assertEquals(4, rows.size());
        assertRow(rows.get(0), "East", 3, 2, "10.00", "20.00");
        assertRow(rows.get(1), "West", 3, 16, "5.00", "15.00");
        assertRow(rows.get(2), "South", 5, 2, "2.00", "4.00");
        assertRow(rows.get(3), "North", 5, 1, "2.00", "2.00");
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
