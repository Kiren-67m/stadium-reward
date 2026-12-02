package itc475.week7.web;

import java.io.IOException;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itc475.week7.preference.PreferenceDraft;
import itc475.week7.preference.PreferenceService;
import itc475.week7.summary.PreferenceSummaryService;

import jakarta.servlet.http.HttpSession;

@Controller
public class PreferenceController {

    private static final String PREVIEW = "importPreview";
    private static final String PREVIEW_MODE = "importPreviewMode";
    private static final String MODE_APPEND = "append";

    private final PreferenceSummaryService preferenceSummaryService;
    private final PreferenceService preferenceService;

    public PreferenceController(PreferenceSummaryService preferenceSummaryService,
                                PreferenceService preferenceService) {
        this.preferenceSummaryService = preferenceSummaryService;
        this.preferenceService = preferenceService;
    }

    @GetMapping("/")
    public String preferencePage(Model model, HttpSession session) {
        model.addAttribute("summaries", preferenceSummaryService.getSummaries());
        Object preview = session.getAttribute(PREVIEW);
        if (preview != null) {
            model.addAttribute("previewRows", preview);
            model.addAttribute("previewAppend", MODE_APPEND.equals(session.getAttribute(PREVIEW_MODE)));
        }
        return "preference";
    }

    @PostMapping("/preferences")
    public String add(@ModelAttribute PreferenceDraft draft, RedirectAttributes redirectAttributes) {
        List<String> errors = preferenceService.findAddProblems(draft);
        if (!errors.isEmpty()) {
            redirectAttributes.addFlashAttribute("errors", errors);
            return "redirect:/";
        }
        preferenceService.add(draft);
        redirectAttributes.addFlashAttribute("successMessage",
                draft.getFirstName() + " " + draft.getLastName() + " was added.");
        return "redirect:/";
    }

    @PostMapping("/preferences/import")
    public String importFile(@RequestParam("file") MultipartFile file,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        return previewFile(file, false, session, redirectAttributes);
    }

    @PostMapping("/preferences/import-append")
    public String importAppend(@RequestParam("file") MultipartFile file,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        return previewFile(file, true, session, redirectAttributes);
    }

    @PostMapping("/preferences/import/submit")
    @SuppressWarnings("unchecked")
    public String submitImport(HttpSession session, RedirectAttributes redirectAttributes) {
        Object preview = session.getAttribute(PREVIEW);
        if (!(preview instanceof List<?> rows) || rows.isEmpty()) {
            clearPreview(session);
            redirectAttributes.addFlashAttribute("errors", List.of("Import the JSON file again."));
            return "redirect:/";
        }
        List<PreferenceDraft> drafts = (List<PreferenceDraft>) rows;
        boolean append = MODE_APPEND.equals(session.getAttribute(PREVIEW_MODE));
        if (append) {
            List<String> errors = preferenceService.findAppendProblems(drafts);
            if (!errors.isEmpty()) {
                clearPreview(session);
                redirectAttributes.addFlashAttribute("errors", errors);
                return "redirect:/";
            }
            preferenceService.appendAll(drafts);
            clearPreview(session);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Imported preferences were added to the existing records.");
            return "redirect:/";
        }
        preferenceService.replaceAll(drafts);
        clearPreview(session);
        redirectAttributes.addFlashAttribute("successMessage", "Imported preferences replaced the old records.");
        return "redirect:/";
    }

    @PostMapping("/preferences/import/cancel")
    public String cancelImport(HttpSession session) {
        clearPreview(session);
        return "redirect:/";
    }

    private String previewFile(MultipartFile file, boolean append, HttpSession session,
                               RedirectAttributes redirectAttributes) {
        try {
            List<PreferenceDraft> rows = preferenceService.readJson(file);
            List<String> errors = append
                    ? preferenceService.findAppendProblems(rows)
                    : preferenceService.findImportProblems(rows);
            if (!errors.isEmpty()) {
                clearPreview(session);
                redirectAttributes.addFlashAttribute("errors", errors);
                return "redirect:/";
            }
            session.setAttribute(PREVIEW, rows);
            session.setAttribute(PREVIEW_MODE, append ? MODE_APPEND : "replace");
        } catch (IOException | IllegalArgumentException ex) {
            clearPreview(session);
            redirectAttributes.addFlashAttribute("errors", List.of(ex.getMessage()));
        }
        return "redirect:/";
    }

    private static void clearPreview(HttpSession session) {
        session.removeAttribute(PREVIEW);
        session.removeAttribute(PREVIEW_MODE);
    }
}