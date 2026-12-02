package itc475.week7.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import itc475.week7.reward.RewardService;

@Controller
public class RewardController {

    private final RewardService rewardService;

    public RewardController(RewardService rewardService) {
        this.rewardService = rewardService;
    }

    @PostMapping("/reward")
    public String reward() {
        rewardService.reward();
        return "redirect:/reward";
    }

    @GetMapping("/reward")
    public String rewardPage(Model model) {
        model.addAttribute("results", rewardService.results());
        return "reward";
    }
}
