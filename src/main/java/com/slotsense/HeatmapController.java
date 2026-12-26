package com.slotsense;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HeatmapController {
    private final PickLineRepository pickLines;

    public HeatmapController(PickLineRepository pickLines) {
        this.pickLines = pickLines;
    }

    @GetMapping("/api/heatmap")
    public List<PickLineRepository.BinPicks> heatmap() {
        return pickLines.picksPerBin();
    }
}
