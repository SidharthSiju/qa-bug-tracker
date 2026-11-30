package com.duc.crqa.common.util;

import com.duc.crqa.bug.repository.BugRepository;
import com.duc.crqa.cr.repository.ChangeRequestRepository;
import com.duc.crqa.testcase.repository.TestCaseRepository;
import java.time.Year;
import java.util.List;
import java.util.function.Predicate;
import org.springframework.stereotype.Service;

@Service
public class NumberGeneratorService {

    private final BugRepository bugRepository;
    private final ChangeRequestRepository changeRequestRepository;
    private final TestCaseRepository testCaseRepository;

    public NumberGeneratorService(BugRepository bugRepository,
                                  ChangeRequestRepository changeRequestRepository,
                                  TestCaseRepository testCaseRepository) {
        this.bugRepository = bugRepository;
        this.changeRequestRepository = changeRequestRepository;
        this.testCaseRepository = testCaseRepository;
    }

    public String nextBugNumber() {
        String prefix = "BUG-" + Year.now().getValue() + "-";
        return next(prefix, bugRepository.findNumbersStartingWith(prefix), bugRepository::existsByBugNumber);
    }

    public String nextCrNumber() {
        String prefix = "CR-" + Year.now().getValue() + "-";
        return next(prefix, changeRequestRepository.findNumbersStartingWith(prefix),
                changeRequestRepository::existsByCrNumber);
    }

    public String nextTestCaseNumber() {
        String prefix = "TC-" + Year.now().getValue() + "-";
        return next(prefix, testCaseRepository.findNumbersStartingWith(prefix),
                testCaseRepository::existsByTestCaseNumber);
    }

    /**
     * The number after the highest one in use, e.g. {@code TC-2026-000095}. Based on the highest existing number, not
     * on how many rows there are: after a deletion the row count drops, and "count + 1" would hand out a number that
     * is still in use (replacing a change request's test cases from a testbook deletes and creates in one go). A number
     * that is somehow taken anyway is skipped.
     */
    static String next(String prefix, List<String> existing, Predicate<String> taken) {
        long highest = 0;
        for (String number : existing) {
            if (number == null || number.length() <= prefix.length()) {
                continue;
            }
            try {
                highest = Math.max(highest, Long.parseLong(number.substring(prefix.length()).trim()));
            } catch (NumberFormatException ignored) {
                // a hand-typed number such as "CR-2026-ABC": not part of the sequence
            }
        }
        long candidate = Math.max(highest, existing.size()) + 1;
        String number = String.format("%s%06d", prefix, candidate);
        while (taken.test(number)) {
            candidate++;
            number = String.format("%s%06d", prefix, candidate);
        }
        return number;
    }
}
