package com.route.lms.report.dao;

import com.route.lms.report.dto.CohortReportRow;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Plain JDBC, without JPA: the report reads a database view and changes nothing.
 */
@Repository
@RequiredArgsConstructor
public class CohortReportDao {

    // The value goes in through the ? placeholder. It is never joined to the SQL text.
    private static final String FIND_COHORTS = """
            SELECT course_title,
                   cohort_name,
                   SUM(enrolled_count) AS enrolled_count,
                   SUM(passed_count) AS passed_count,
                   AVG(average_final_grade) AS average_final_grade
            FROM cohort_report_view
            GROUP BY cohort_id, course_title, cohort_name
            HAVING SUM(enrolled_count) >= ?
            ORDER BY course_title, cohort_name, cohort_id
            """;

    private static final RowMapper<CohortReportRow> ROW_MAPPER = (row, rowNumber) -> new CohortReportRow(
            row.getString("course_title"),
            row.getString("cohort_name"),
            row.getInt("enrolled_count"),
            row.getInt("passed_count"),
            row.getBigDecimal("average_final_grade"));

    private final JdbcTemplate jdbcTemplate;

    public List<CohortReportRow> findCohorts(int minEnrollments) {
        return jdbcTemplate.query(FIND_COHORTS, ROW_MAPPER, minEnrollments);
    }
}
