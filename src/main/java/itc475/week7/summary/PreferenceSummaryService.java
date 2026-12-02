package itc475.week7.summary;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import itc475.week7.config.StandDefinition;
import itc475.week7.config.StadiumProperties;
import itc475.week7.preference.PreferenceRepository;

@Service
public class PreferenceSummaryService {

    private final StadiumProperties stadiumProperties;
    private final PreferenceRepository preferenceRepository;

    public PreferenceSummaryService(StadiumProperties stadiumProperties,
                                    PreferenceRepository preferenceRepository) {
        this.stadiumProperties = stadiumProperties;
        this.preferenceRepository = preferenceRepository;
    }

    public List<StandSummary> getSummaries() {
        List<StandSummary> rows = new ArrayList<>();
        for (StandDefinition stand : stadiumProperties.getStands()) {
            int preferred = (int) preferenceRepository.countByPreferredStand(
                    stand.getPosition().toUpperCase());
            rows.add(toSummary(stand, preferred));
        }
        return rows;
    }

    /**
     * Earnings use the preferred count until it passes the number of seats
     * the stand actually has. A stand with 16 preferences and 3 seats
     * bills as 3 times the discount price.
     */
    static StandSummary toSummary(StandDefinition stand, int preferredSeats) {
        int billableSeats = Math.min(preferredSeats, stand.getAvailableSeats());
        BigDecimal earnings = stand.getDiscountPrice().multiply(BigDecimal.valueOf(billableSeats));
        return new StandSummary(
                stand.getPosition(),
                stand.getAvailableSeats(),
                preferredSeats,
                stand.getDiscountPrice(),
                earnings);
    }
}