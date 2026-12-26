package com.slotsense;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PickLineRepository extends JpaRepository<PickLine, Long> {
    interface BinPicks {
        String getCode();
        int getRowNo();
        int getColNo();
        long getPicks();
    }

    // Left join keeps bins that were never picked
    @Query("""
            select b.code as code, b.rowNo as rowNo, b.colNo as colNo, count(p.id) as picks
            from Bin b left join PickLine p on p.bin = b
            group by b.id, b.code, b.rowNo, b.colNo
            """)
    List<BinPicks> picksPerBin();
}
