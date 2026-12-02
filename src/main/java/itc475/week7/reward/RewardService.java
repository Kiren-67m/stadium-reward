package itc475.week7.reward;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import itc475.week7.config.StandDefinition;
import itc475.week7.config.StadiumProperties;
import itc475.week7.preference.Preference;
import itc475.week7.preference.PreferenceRepository;

@Service
public class RewardService {

    static final double MILITARY_WEIGHT = 0.8;
    static final double OTHER_WEIGHT = 0.2;

    private final PreferenceRepository preferenceRepository;
    private final RewardAssignmentRepository rewardAssignmentRepository;
    private final StadiumProperties stadiumProperties;

    public RewardService(PreferenceRepository preferenceRepository,
                         RewardAssignmentRepository rewardAssignmentRepository,
                         StadiumProperties stadiumProperties) {
        this.preferenceRepository = preferenceRepository;
        this.rewardAssignmentRepository = rewardAssignmentRepository;
        this.stadiumProperties = stadiumProperties;
    }

    /**
     * Clears the previous seat assignments and runs the reward rules again.
     */
    @Transactional
    public void reward() {
        List<RewardAssignment> rows = assign(
                preferenceRepository.findAll(),
                stadiumProperties.getStands(),
                new Random());
        rewardAssignmentRepository.deleteAllInBatch();
        rewardAssignmentRepository.saveAll(rows);
    }

    public List<RewardResult> results() {
        Map<Long, Preference> fans = new HashMap<>();
        for (Preference fan : preferenceRepository.findAll()) {
            fans.put(fan.getPreferenceId(), fan);
        }
        List<RewardResult> rows = new ArrayList<>();
        for (RewardAssignment assignment : rewardAssignmentRepository.findAll()) {
            Preference fan = fans.get(assignment.getPreferenceId());
            if (fan == null) {
                continue;
            }
            rows.add(new RewardResult(
                    fan.getFirstName(),
                    fan.getLastName(),
                    fan.getEmail(),
                    fan.getPhone(),
                    fan.getPreferredStand(),
                    assignment.getSeatNumber()));
        }
        return ordered(rows);
    }

    static List<RewardResult> ordered(List<RewardResult> rows) {
        List<RewardResult> copy = new ArrayList<>(rows);
        copy.sort(Comparator.comparing(RewardResult::preferredStand).thenComparing(RewardResult::seat));
        return copy;
    }

    static List<RewardAssignment> assign(List<Preference> fans, List<StandDefinition> stands, Random random) {
        Map<String, List<Preference>> byStand = new HashMap<>();
        for (Preference fan : fans) {
            String stand = fan.getPreferredStand() == null
                    ? ""
                    : fan.getPreferredStand().toUpperCase(Locale.ROOT);
            byStand.computeIfAbsent(stand, key -> new ArrayList<>()).add(fan);
        }

        List<RewardAssignment> assigned = new ArrayList<>();
        for (StandDefinition stand : stands) {
            String code = stand.getPosition().toUpperCase(Locale.ROOT);
            List<String> seats = stand.getReservedSeats();
            List<Preference> winners = select(
                    code,
                    byStand.getOrDefault(code, List.of()),
                    seats.size(),
                    random);
            int count = Math.min(winners.size(), seats.size());
            for (int i = 0; i < count; i++) {
                RewardAssignment row = new RewardAssignment();
                row.setPreferenceId(winners.get(i).getPreferenceId());
                row.setSeatNumber(seats.get(i));
                assigned.add(row);
            }
        }
        return assigned;
    }

    static List<Preference> select(String stand, List<Preference> fans, int seatCount, Random random) {
        if (fans.isEmpty() || seatCount <= 0) {
            return List.of();
        }
        List<Preference> pool = new ArrayList<>(fans);
        if ("EAST".equals(stand) || "WEST".equals(stand)) {
            pool.sort(Comparator.comparing(Preference::getReservationTime)
                    .thenComparing(Preference::getPreferenceId, Comparator.nullsLast(Long::compareTo)));
            return copyFirst(pool, seatCount);
        }
        if ("SOUTH".equals(stand)) {
            Collections.shuffle(pool, random);
            return copyFirst(pool, seatCount);
        }
        if ("NORTH".equals(stand)) {
            return drawWeighted(pool, seatCount, random);
        }
        return List.of();
    }

    /**
     * One draw per open North seat. MLT weighs 0.8. Every other occupation
     * weighs 0.2. The chosen fan is removed before the next seat is drawn.
     */
    static List<Preference> drawWeighted(List<Preference> fans, int seatCount, Random random) {
        List<Preference> pool = new ArrayList<>(fans);
        List<Preference> winners = new ArrayList<>();
        int picks = Math.min(seatCount, pool.size());
        for (int i = 0; i < picks; i++) {
            winners.add(drawOne(pool, random));
        }
        return winners;
    }

    private static Preference drawOne(List<Preference> pool, Random random) {
        double total = 0;
        for (Preference fan : pool) {
            total += weight(fan);
        }
        double target = random.nextDouble() * total;
        double cursor = 0;
        for (int i = 0; i < pool.size(); i++) {
            cursor += weight(pool.get(i));
            if (target < cursor || i == pool.size() - 1) {
                return pool.remove(i);
            }
        }
        return pool.remove(pool.size() - 1);
    }

    static double weight(Preference fan) {
        return "MLT".equals(fan.getOccupationCode()) ? MILITARY_WEIGHT : OTHER_WEIGHT;
    }

    private static List<Preference> copyFirst(List<Preference> fans, int seatCount) {
        return new ArrayList<>(fans.subList(0, Math.min(seatCount, fans.size())));
    }
}
