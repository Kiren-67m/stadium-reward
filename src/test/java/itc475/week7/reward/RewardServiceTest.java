package itc475.week7.reward;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import itc475.week7.config.StandDefinition;
import itc475.week7.preference.Preference;

class RewardServiceTest {

    @Test
    void eastAndWestKeepTheEarliestFans() {
        List<Preference> fans = List.of(
                fan(1L, "STU", "EAST", "2024-04-11 08:30:00.000"),
                fan(2L, "EDU", "EAST", "2024-04-11 08:00:00.000"),
                fan(3L, "OTH", "EAST", "2024-04-11 09:00:00.000"),
                fan(4L, "MLT", "EAST", "2024-04-11 07:00:00.000"),
                fan(5L, "STU", "WEST", "2024-04-11 12:00:00.000"),
                fan(6L, "MLT", "WEST", "2024-04-11 10:00:00.000"));

        List<RewardAssignment> rows = RewardService.assign(fans, stands(), new Random(1));

        assertEquals(List.of(4L, 2L, 1L), idsForSeats(rows, "E001", "E002", "E003"));
        assertEquals(List.of(6L, 5L), idsForSeats(rows, "W501", "W502"));
        assertTrue(rows.stream().noneMatch(row -> row.getPreferenceId().equals(3L)));
    }

    @Test
    void southKeepsFiveFansWhenMoreThanFiveAsk() {
        List<Preference> fans = new ArrayList<>();
        for (long id = 1; id <= 7; id++) {
            fans.add(fan(id, "STU", "SOUTH", "2024-04-11 08:00:00.000"));
        }

        List<RewardAssignment> first = RewardService.assign(fans, stands(), new Random(4));
        List<RewardAssignment> second = RewardService.assign(fans, stands(), new Random(4));

        assertEquals(5, first.size());
        assertEquals(List.of("S101", "S102", "S103", "S104", "S105"),
                first.stream().map(RewardAssignment::getSeatNumber).toList());
        assertEquals(ids(first), ids(second));
    }

    @Test
    void northDrawUsesMilitaryWeight() {
        List<Preference> fans = List.of(
                fan(1L, "STU", "NORTH", "2024-04-11 08:00:00.000"),
                fan(2L, "MLT", "NORTH", "2024-04-11 09:00:00.000"),
                fan(3L, "OTH", "NORTH", "2024-04-11 10:00:00.000"));

        assertEquals(1L, drawOne(fans, 0.0));
        assertEquals(2L, drawOne(fans, 0.5));
        assertEquals(3L, drawOne(fans, 0.95));
    }

    @Test
    void northGivesTheEarlyDrawToMilitaryEvenWhenThatFanIsLast() {
        List<Preference> fans = new ArrayList<>();
        for (long id = 1; id <= 5; id++) {
            fans.add(fan(id, "STU", "NORTH", "2024-04-11 08:00:00.000"));
        }
        fans.add(fan(6L, "MLT", "NORTH", "2024-04-11 12:00:00.000"));

        List<Preference> winners = RewardService.drawWeighted(fans, 5, new ScriptedRandom(0.6, 0, 0, 0, 0));

        assertEquals(6L, winners.get(0).getPreferenceId());
        assertEquals(5, winners.size());
        assertTrue(winners.stream().noneMatch(fan -> fan.getPreferenceId().equals(5L)));
    }

    @Test
    void northSeatsEveryoneWhenFiveOrFewerAsk() {
        List<Preference> fans = List.of(
                fan(1L, "STU", "NORTH", "2024-04-11 08:00:00.000"),
                fan(2L, "MLT", "NORTH", "2024-04-11 09:00:00.000"));

        List<RewardAssignment> rows = RewardService.assign(fans, stands(), new ScriptedRandom(0.9, 0));

        assertEquals(List.of(2L, 1L), idsForSeats(rows, "N601", "N602"));
    }

    @Test
    void resultsAreSortedByStandThenSeat() {
        List<RewardResult> rows = RewardService.ordered(List.of(
                result("WEST", "W503"),
                result("EAST", "E002"),
                result("NORTH", "N601"),
                result("EAST", "E001"),
                result("SOUTH", "S101")));

        assertEquals(List.of("E001", "E002", "N601", "S101", "W503"),
                rows.stream().map(RewardResult::seat).toList());
    }

    private static Long drawOne(List<Preference> fans, double nextDouble) {
        return RewardService.drawWeighted(fans, 1, new ScriptedRandom(nextDouble))
                .get(0)
                .getPreferenceId();
    }

    private static List<Long> idsForSeats(List<RewardAssignment> rows, String... seats) {
        List<Long> ids = new ArrayList<>();
        for (String seat : seats) {
            ids.add(rows.stream()
                    .filter(row -> seat.equals(row.getSeatNumber()))
                    .findFirst()
                    .orElseThrow()
                    .getPreferenceId());
        }
        return ids;
    }

    private static List<Long> ids(List<RewardAssignment> rows) {
        return rows.stream().map(RewardAssignment::getPreferenceId).toList();
    }

    private static RewardResult result(String stand, String seat) {
        return new RewardResult("A", "B", "a@dummy.edu", "517-555-0100", stand, seat);
    }

    private static Preference fan(Long id, String occupation, String stand, String time) {
        Preference preference = new Preference();
        preference.setPreferenceId(id);
        preference.setFirstName("Fan");
        preference.setLastName(String.valueOf(id));
        preference.setEmail("fan@dummy.edu");
        preference.setPhone("517-555-0100");
        preference.setOccupationCode(occupation);
        preference.setPreferredStand(stand);
        preference.setReservationTime(LocalDateTime.parse(time.replace(" ", "T")));
        return preference;
    }

    private static List<StandDefinition> stands() {
        return List.of(
                stand("East", "E001", "E002", "E003"),
                stand("West", "W501", "W502", "W503"),
                stand("South", "S101", "S102", "S103", "S104", "S105"),
                stand("North", "N601", "N602", "N603", "N604", "N605"));
    }

    private static StandDefinition stand(String position, String... seats) {
        StandDefinition stand = new StandDefinition();
        stand.setPosition(position);
        stand.setReservedSeats(List.of(seats));
        return stand;
    }

    private static final class ScriptedRandom extends Random {
        private final double[] values;
        private int index;

        private ScriptedRandom(double... values) {
            this.values = values;
        }

        @Override
        public double nextDouble() {
            return values[index++];
        }
    }
}
