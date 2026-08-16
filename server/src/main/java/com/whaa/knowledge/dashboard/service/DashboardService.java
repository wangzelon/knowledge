package com.whaa.knowledge.dashboard.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class DashboardService {
    private static final Pattern WORD_SEPARATOR = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Set<String> STOP_WORDS = Set.of("什么", "怎么", "如何", "是否", "可以", "请问", "一下", "一个", "这个", "那个", "我们", "你们", "文档", "知识库");
    private final JdbcTemplate jdbc;

    DashboardService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public DashboardStatistics statistics() {
        Summary summary = new Summary(count("sys_user"), count("knowledge_document"),
                queryLong("select count(*) from knowledge_document where status='COMPLETED'"),
                queryLong("select count(*) from chat_message where role='USER'"));
        return new DashboardStatistics(summary, activityTrend(), categoryDistribution(), statusDistribution(), hotWords(), citationRanking());
    }

    private long count(String table) { return queryLong("select count(*) from " + table); }
    private long queryLong(String sql) { Long value = jdbc.queryForObject(sql, Long.class); return value == null ? 0 : value; }

    private List<TrendPoint> activityTrend() {
        Map<LocalDate, long[]> values = new HashMap<>();
        jdbc.query("select date(created_at) day, count(*) total from knowledge_document where created_at >= date_sub(curdate(), interval 6 day) group by date(created_at)",
                (org.springframework.jdbc.core.RowCallbackHandler) rs -> values.computeIfAbsent(rs.getDate("day").toLocalDate(), ignored -> new long[2])[0] = rs.getLong("total"));
        jdbc.query("select date(created_at) day, count(*) total from chat_message where role='USER' and created_at >= date_sub(curdate(), interval 6 day) group by date(created_at)",
                (org.springframework.jdbc.core.RowCallbackHandler) rs -> values.computeIfAbsent(rs.getDate("day").toLocalDate(), ignored -> new long[2])[1] = rs.getLong("total"));
        List<TrendPoint> result = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = 6; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i); long[] item = values.getOrDefault(day, new long[2]);
            result.add(new TrendPoint(day.format(formatter), item[0], item[1]));
        }
        return result;
    }

    private List<NameValue> categoryDistribution() {
        return jdbc.query("select coalesce(c.name, '未分类') name, count(d.id) value from knowledge_document d left join knowledge_category c on c.id=d.category_id group by c.id,c.name order by value desc",
                (rs, rowNum) -> new NameValue(rs.getString("name"), rs.getLong("value")));
    }

    private List<NameValue> statusDistribution() {
        return jdbc.query("select status name, count(*) value from knowledge_document group by status order by value desc",
                (rs, rowNum) -> new NameValue(rs.getString("name"), rs.getLong("value")));
    }

    private List<NameValue> hotWords() {
        Map<String, Long> frequencies = new HashMap<>();
        List<String> questions = jdbc.queryForList("select content from chat_message where role='USER' order by id desc limit 500", String.class);
        for (String question : questions) {
            if (question == null) continue;
            for (String word : WORD_SEPARATOR.split(question.toLowerCase(Locale.ROOT))) {
                if (word.length() >= 2 && word.length() <= 12 && !STOP_WORDS.contains(word)) frequencies.merge(word, 1L, Long::sum);
            }
        }
        return top(frequencies, 12);
    }

    private List<NameValue> citationRanking() {
        Map<String, Long> frequencies = new HashMap<>();
        List<String> citations = jdbc.queryForList("select citations from chat_message where role='ASSISTANT' and citations is not null order by id desc limit 1000", String.class);
        for (String citation : citations) {
            try {
                JSONArray items = JSON.parseArray(citation);
                for (Object item : items) {
                    String filename = ((JSONObject) item).getString("filename");
                    if (filename != null && !filename.isBlank()) frequencies.merge(filename, 1L, Long::sum);
                }
            } catch (RuntimeException ignored) { /* Ignore legacy malformed citation data. */ }
        }
        return top(frequencies, 8);
    }

    private List<NameValue> top(Map<String, Long> values, int limit) {
        return values.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(limit).map(item -> new NameValue(item.getKey(), item.getValue())).toList();
    }

    public record DashboardStatistics(Summary summary, List<TrendPoint> activityTrend, List<NameValue> categoryDistribution,
                                      List<NameValue> statusDistribution, List<NameValue> hotWords, List<NameValue> citationRanking) {}
    public record Summary(long users, long documents, long completedDocuments, long questions) {}
    public record TrendPoint(String date, long documents, long questions) {}
    public record NameValue(String name, long value) {}
}
