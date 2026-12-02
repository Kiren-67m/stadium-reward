package itc475.week7.preference;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class PreferenceService {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private final PreferenceRepository preferenceRepository;
    private final ObjectMapper objectMapper;

    public PreferenceService(PreferenceRepository preferenceRepository, ObjectMapper objectMapper) {
        this.preferenceRepository = preferenceRepository;
        this.objectMapper = objectMapper;
    }

    public List<PreferenceDraft> readJson(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Choose a .json file.");
        }
        try {
            List<PreferenceDraft> rows = objectMapper.readValue(
                    file.getBytes(), new TypeReference<List<PreferenceDraft>>() {});
            if (rows == null || rows.isEmpty()) {
                throw new IllegalArgumentException("The JSON file has no preferences.");
            }
            return rows;
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (RuntimeException | IOException ex) {
            throw new IllegalArgumentException(
                    "The file must be a JSON array. Each item needs firstName, lastName, email, phone, firstOccupation, preferredStand, and reservationTime.");
        }
    }

    public List<String> findAddProblems(PreferenceDraft draft) {
        List<String> errors = new ArrayList<>();
        clean(draft);
        checkFields(draft, errors);
        if (errors.isEmpty()
                && preferenceRepository.existsByFirstNameIgnoreCaseAndLastNameIgnoreCase(
                        draft.getFirstName(), draft.getLastName())) {
            errors.add(displayName(draft) + " is already in the preference list.");
        }
        return errors;
    }

    public List<String> findImportProblems(List<PreferenceDraft> rows) {
        return findProblems(rows, false);
    }

    /**
     * Same checks as Import, plus names that are already saved.
     * Append keeps the current rows, so a repeated first and last name is rejected.
     */
    public List<String> findAppendProblems(List<PreferenceDraft> rows) {
        return findProblems(rows, true);
    }

    @Transactional
    public void add(PreferenceDraft draft) {
        preferenceRepository.save(toEntity(draft));
    }

    @Transactional
    public void replaceAll(List<PreferenceDraft> drafts) {
        preferenceRepository.deleteAll();
        saveAll(drafts);
    }

    @Transactional
    public void appendAll(List<PreferenceDraft> drafts) {
        saveAll(drafts);
    }

    private void saveAll(List<PreferenceDraft> drafts) {
        List<Preference> rows = new ArrayList<>();
        for (PreferenceDraft draft : drafts) {
            rows.add(toEntity(draft));
        }
        preferenceRepository.saveAll(rows);
    }

    private List<String> findProblems(List<PreferenceDraft> rows, boolean checkExisting) {
        List<String> errors = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        Set<String> reported = new LinkedHashSet<>();
        for (PreferenceDraft draft : rows) {
            clean(draft);
            checkFields(draft, errors);
            String key = nameKey(draft);
            if (key.isBlank()) {
                continue;
            }
            boolean repeatedInFile = !seen.add(key);
            boolean alreadySaved = checkExisting && preferenceRepository
                    .existsByFirstNameIgnoreCaseAndLastNameIgnoreCase(
                            draft.getFirstName(), draft.getLastName());
            if ((repeatedInFile || alreadySaved) && reported.add(key)) {
                errors.add("Duplicate name: " + displayName(draft));
            }
        }
        return errors;
    }

    private Preference toEntity(PreferenceDraft draft) {
        Preference preference = new Preference();
        preference.setFirstName(draft.getFirstName().trim());
        preference.setLastName(draft.getLastName().trim());
        preference.setEmail(draft.getEmail().trim());
        preference.setPhone(draft.getPhone().trim());
        preference.setOccupationCode(draft.getFirstOccupation().trim());
        preference.setPreferredStand(draft.getPreferredStand().trim());
        preference.setReservationTime(LocalDateTime.parse(draft.getReservationTime().trim(), TIME_FORMAT));
        return preference;
    }

    private static void clean(PreferenceDraft draft) {
        draft.setFirstName(trim(draft.getFirstName()));
        draft.setLastName(trim(draft.getLastName()));
        draft.setEmail(trim(draft.getEmail()));
        draft.setPhone(trim(draft.getPhone()));
        draft.setFirstOccupation(trim(draft.getFirstOccupation()));
        draft.setPreferredStand(trim(draft.getPreferredStand()));
        draft.setReservationTime(trim(draft.getReservationTime()));
    }

    private static void checkFields(PreferenceDraft draft, List<String> errors) {
        require(draft.getFirstName(), "First Name is required.", errors);
        require(draft.getLastName(), "Last Name is required.", errors);
        require(draft.getEmail(), "Email is required.", errors);
        require(draft.getPhone(), "Phone Number is required.", errors);
        require(draft.getFirstOccupation(), "First Occupation is required.", errors);
        require(draft.getPreferredStand(), "Preferred Stand Position is required.", errors);
        require(draft.getReservationTime(), "Reservation Time is required.", errors);

        if (!draft.getFirstOccupation().isBlank()
                && !Set.of("STU", "EDU", "MLT", "OTH").contains(draft.getFirstOccupation())) {
            errors.add("First Occupation must be Student, Educator, Military, or Others.");
        }
        if (!draft.getPreferredStand().isBlank()
                && !Set.of("EAST", "WEST", "SOUTH", "NORTH").contains(draft.getPreferredStand())) {
            errors.add("Preferred Stand Position must be EAST, WEST, SOUTH, or NORTH.");
        }
        if (!draft.getReservationTime().isBlank()) {
            try {
                LocalDateTime.parse(draft.getReservationTime(), TIME_FORMAT);
            } catch (DateTimeParseException ex) {
                errors.add("Reservation Time must use yyyy-MM-dd HH:mm:ss.SSS. Example: 2024-04-11 08:00:12.234.");
            }
        }
        if (draft.getEmail().length() > 200) {
            errors.add("Email is too long.");
        }
        if (draft.getPhone().length() > 20) {
            errors.add("Phone Number is too long.");
        }
    }

    private static void require(String value, String message, List<String> errors) {
        if (value == null || value.isBlank()) {
            errors.add(message);
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String nameKey(PreferenceDraft draft) {
        return (trim(draft.getFirstName()) + " " + trim(draft.getLastName())).toLowerCase(Locale.ROOT);
    }

    private static String displayName(PreferenceDraft draft) {
        return trim(draft.getFirstName()) + " " + trim(draft.getLastName());
    }
}