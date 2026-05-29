package cn.ppsnav.circle.service.impl;

import cn.ppsnav.circle.model.vo.SolarTermVO;
import cn.ppsnav.circle.service.CircleService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** 圈内首页 Service 实现（节气数据全部静态硬编码，无数据库依赖） */
@Service
public class CircleServiceImpl implements CircleService {

    /** 节气静态配置（名称 → 颜色 + 文案） */
    private record SolarTermDef(
            String gradientFrom, String gradientTo,
            String tagline, String description) {
    }

    private static final Map<String, SolarTermDef> META = new HashMap<>();
    /** 日期 → 节气名称；TreeMap 保证升序，支持 floorEntry */
    private static final TreeMap<LocalDate, String> DATES = new TreeMap<>();

    static {
        // ---- 节气配置 ----
        META.put("小寒", new SolarTermDef("#E8EDF5", "#D5DDE8",
                "小寒时节 · 寒气渐盛",
                "小寒是冬季最寒冷的节气之一，此时宜补肾养阳、御寒保暖，饮食以温热为主，少食生冷。"));
        META.put("大寒", new SolarTermDef("#E8EDF5", "#D5DDE8",
                "大寒岁末 · 御寒进补",
                "大寒是一年中最冷的时节，养生重在温阳补肾，饮食宜热补，早睡晚起护阳气，做好保暖防寒。"));
        META.put("立春", new SolarTermDef("#EBF5E8", "#D8ECD5",
                "立春伊始 · 万象更新",
                "立春标志着春天的开始，阳气初升，饮食宜清淡，多食绿色蔬菜，舒展筋骨迎接春日生机。"));
        META.put("雨水", new SolarTermDef("#EBF5E8", "#D8ECD5",
                "雨水时节 · 春雨滋润",
                "雨水前后降水增多，空气湿润。宜养脾护胃，避免湿气入侵，饮食以健脾祛湿为主。"));
        META.put("惊蛰", new SolarTermDef("#F0F5E8", "#E2EDD5",
                "惊蛰春雷 · 万物萌发",
                "惊蛰时节春雷响，万物复苏。宜疏肝理气，多做户外运动，饮食清淡以养肝气，舒畅情志。"));
        META.put("春分", new SolarTermDef("#F0F5E8", "#E2EDD5",
                "春分平和 · 阴阳相衡",
                "春分昼夜等长，阴阳平衡，是调养身体的好时机。宜情志舒畅，均衡饮食，保持规律作息。"));
        META.put("清明", new SolarTermDef("#E8F2EC", "#D5E8DC",
                "清明时节 · 养肝护脾",
                "清明时雨水充沛，万物清洁明净。宜踏青赏春、疏肝解郁，饮食以清淡养肝为主，少食油腻。"));
        META.put("谷雨", new SolarTermDef("#E8F2EC", "#D5E8DC",
                "谷雨时分 · 祛湿养生",
                "谷雨是春季最后一个节气，雨水滋养万物。宜祛湿健脾，注意防潮保暖，调节情志迎接夏日。"));
        META.put("立夏", new SolarTermDef("#F5EBD3", "#E8F0EC",
                "立夏之始 · 养心护阳",
                "立夏标志夏季来临，阳气渐旺。宜养心安神，清淡饮食，避免过度劳累耗伤心气，适当午休。"));
        META.put("小满", new SolarTermDef("#F5EED3", "#EDF5D3",
                "小满将至 · 万物盈实",
                "小满时节万物繁茂，湿热渐盛。宜健脾祛湿、清热利水，饮食以清淡苦味为主，注意防暑。"));
        META.put("芒种", new SolarTermDef("#F5F0D0", "#F0ECC8",
                "芒种时节 · 顺应天时",
                "芒种时分暑热渐盛，湿气较重。宜清心祛暑，晚睡早起，注意补水防暑，保持心情舒畅。"));
        META.put("夏至", new SolarTermDef("#F5F0D0", "#F0ECC8",
                "夏至阳极 · 滋阴降火",
                "夏至是一年中白昼最长的时节，阳气达到极致。宜滋阴清心，避开午时烈日，饮食苦寒降火。"));
        META.put("小暑", new SolarTermDef("#FFF5E0", "#FFEDD0",
                "小暑炎夏 · 消暑养心",
                "小暑时节天气炎热，汗液增多。宜消暑养心，清淡饮食，保持心情平静，防暑降温保津液。"));
        META.put("大暑", new SolarTermDef("#FFF5E0", "#FFEDD0",
                "大暑酷热 · 清热解暑",
                "大暑是一年中最热的节气，人体消耗大。宜清热解暑，充分补水，饮食清淡，适时避暑静养。"));
        META.put("立秋", new SolarTermDef("#F5EAD5", "#EDE0C5",
                "立秋初凉 · 润肺养阴",
                "立秋标志秋天开始，暑气渐退。宜润肺养阴，早睡早起，饮食以滋阴润燥为主，预防秋燥。"));
        META.put("处暑", new SolarTermDef("#F5EAD5", "#EDE0C5",
                "处暑末暑 · 滋阴润燥",
                "处暑意味着炎热的夏天即将结束，温差逐渐加大。宜润肺养阴，适当秋补，注意防秋燥伤肺。"));
        META.put("白露", new SolarTermDef("#EAF0EC", "#D8E8DC",
                "白露清晨 · 防燥养肺",
                "白露时节天气转凉，晨露增多。宜养肺防燥，早晚注意保暖，多食滋阴润肺的食物如梨、百合。"));
        META.put("秋分", new SolarTermDef("#EAF0EC", "#D8E8DC",
                "秋分平静 · 收敛养阴",
                "秋分昼夜等长，阴阳相衡。宜收敛情志，注意保暖，饮食平补，为冬季进补打好基础。"));
        META.put("寒露", new SolarTermDef("#EAE8F0", "#DDD8E8",
                "寒露深秋 · 温补滋阴",
                "寒露时节气温明显降低，露水渐冷。宜温补滋阴，及时添衣，饮食以润燥温补为主，固护正气。"));
        META.put("霜降", new SolarTermDef("#EAE8F0", "#DDD8E8",
                "霜降晚秋 · 温补防寒",
                "霜降是秋季最后一个节气，气温骤降。宜平补温润，注意保暖足部，为冬季来临做好准备。"));
        META.put("立冬", new SolarTermDef("#E5ECF5", "#D5E0EE",
                "立冬初冬 · 藏阳补肾",
                "立冬标志冬季的开始，阳气潜藏。宜补肾藏精，早睡晚起，饮食温热滋补，固护阳气御寒。"));
        META.put("小雪", new SolarTermDef("#E5ECF5", "#D5E0EE",
                "小雪飘落 · 温阳驱寒",
                "小雪时节气温持续下降，降雪渐多。宜温阳驱寒，多晒太阳，饮食温补，保持情志平和舒畅。"));
        META.put("大雪", new SolarTermDef("#E0EBF5", "#D0DCEE",
                "大雪积雪 · 补肾御寒",
                "大雪时节天气最为寒冷，降雪增多。宜补肾御寒，减少户外活动，饮食以温热滋补为主，护阳固本。"));
        META.put("冬至", new SolarTermDef("#E0EBF5", "#D0DCEE",
                "冬至数九 · 扶阳固本",
                "冬至是一年中白昼最短的节气，阴气最盛阳气始生。宜扶阳固本，补肾益精，饮食温补，早睡养阳。"));

        // ---- 节气日期（2024–2028） ----
        // 2024
        DATES.put(LocalDate.of(2024, 1, 6), "小寒");
        DATES.put(LocalDate.of(2024, 1, 20), "大寒");
        DATES.put(LocalDate.of(2024, 2, 4), "立春");
        DATES.put(LocalDate.of(2024, 2, 19), "雨水");
        DATES.put(LocalDate.of(2024, 3, 5), "惊蛰");
        DATES.put(LocalDate.of(2024, 3, 20), "春分");
        DATES.put(LocalDate.of(2024, 4, 4), "清明");
        DATES.put(LocalDate.of(2024, 4, 20), "谷雨");
        DATES.put(LocalDate.of(2024, 5, 5), "立夏");
        DATES.put(LocalDate.of(2024, 5, 20), "小满");
        DATES.put(LocalDate.of(2024, 6, 5), "芒种");
        DATES.put(LocalDate.of(2024, 6, 21), "夏至");
        DATES.put(LocalDate.of(2024, 7, 6), "小暑");
        DATES.put(LocalDate.of(2024, 7, 22), "大暑");
        DATES.put(LocalDate.of(2024, 8, 7), "立秋");
        DATES.put(LocalDate.of(2024, 8, 22), "处暑");
        DATES.put(LocalDate.of(2024, 9, 7), "白露");
        DATES.put(LocalDate.of(2024, 9, 22), "秋分");
        DATES.put(LocalDate.of(2024, 10, 8), "寒露");
        DATES.put(LocalDate.of(2024, 10, 23), "霜降");
        DATES.put(LocalDate.of(2024, 11, 7), "立冬");
        DATES.put(LocalDate.of(2024, 11, 22), "小雪");
        DATES.put(LocalDate.of(2024, 12, 7), "大雪");
        DATES.put(LocalDate.of(2024, 12, 21), "冬至");

        // 2025
        DATES.put(LocalDate.of(2025, 1, 5), "小寒");
        DATES.put(LocalDate.of(2025, 1, 20), "大寒");
        DATES.put(LocalDate.of(2025, 2, 3), "立春");
        DATES.put(LocalDate.of(2025, 2, 18), "雨水");
        DATES.put(LocalDate.of(2025, 3, 5), "惊蛰");
        DATES.put(LocalDate.of(2025, 3, 20), "春分");
        DATES.put(LocalDate.of(2025, 4, 5), "清明");
        DATES.put(LocalDate.of(2025, 4, 20), "谷雨");
        DATES.put(LocalDate.of(2025, 5, 5), "立夏");
        DATES.put(LocalDate.of(2025, 5, 21), "小满");
        DATES.put(LocalDate.of(2025, 6, 5), "芒种");
        DATES.put(LocalDate.of(2025, 6, 21), "夏至");
        DATES.put(LocalDate.of(2025, 7, 7), "小暑");
        DATES.put(LocalDate.of(2025, 7, 22), "大暑");
        DATES.put(LocalDate.of(2025, 8, 7), "立秋");
        DATES.put(LocalDate.of(2025, 8, 23), "处暑");
        DATES.put(LocalDate.of(2025, 9, 7), "白露");
        DATES.put(LocalDate.of(2025, 9, 23), "秋分");
        DATES.put(LocalDate.of(2025, 10, 8), "寒露");
        DATES.put(LocalDate.of(2025, 10, 23), "霜降");
        DATES.put(LocalDate.of(2025, 11, 7), "立冬");
        DATES.put(LocalDate.of(2025, 11, 22), "小雪");
        DATES.put(LocalDate.of(2025, 12, 7), "大雪");
        DATES.put(LocalDate.of(2025, 12, 22), "冬至");

        // 2026
        DATES.put(LocalDate.of(2026, 1, 5), "小寒");
        DATES.put(LocalDate.of(2026, 1, 20), "大寒");
        DATES.put(LocalDate.of(2026, 2, 4), "立春");
        DATES.put(LocalDate.of(2026, 2, 19), "雨水");
        DATES.put(LocalDate.of(2026, 3, 6), "惊蛰");
        DATES.put(LocalDate.of(2026, 3, 21), "春分");
        DATES.put(LocalDate.of(2026, 4, 5), "清明");
        DATES.put(LocalDate.of(2026, 4, 20), "谷雨");
        DATES.put(LocalDate.of(2026, 5, 5), "立夏");
        DATES.put(LocalDate.of(2026, 5, 21), "小满");
        DATES.put(LocalDate.of(2026, 6, 6), "芒种");
        DATES.put(LocalDate.of(2026, 6, 21), "夏至");
        DATES.put(LocalDate.of(2026, 7, 7), "小暑");
        DATES.put(LocalDate.of(2026, 7, 23), "大暑");
        DATES.put(LocalDate.of(2026, 8, 7), "立秋");
        DATES.put(LocalDate.of(2026, 8, 23), "处暑");
        DATES.put(LocalDate.of(2026, 9, 8), "白露");
        DATES.put(LocalDate.of(2026, 9, 23), "秋分");
        DATES.put(LocalDate.of(2026, 10, 8), "寒露");
        DATES.put(LocalDate.of(2026, 10, 23), "霜降");
        DATES.put(LocalDate.of(2026, 11, 7), "立冬");
        DATES.put(LocalDate.of(2026, 11, 22), "小雪");
        DATES.put(LocalDate.of(2026, 12, 7), "大雪");
        DATES.put(LocalDate.of(2026, 12, 22), "冬至");

        // 2027
        DATES.put(LocalDate.of(2027, 1, 5), "小寒");
        DATES.put(LocalDate.of(2027, 1, 20), "大寒");
        DATES.put(LocalDate.of(2027, 2, 4), "立春");
        DATES.put(LocalDate.of(2027, 2, 18), "雨水");
        DATES.put(LocalDate.of(2027, 3, 6), "惊蛰");
        DATES.put(LocalDate.of(2027, 3, 21), "春分");
        DATES.put(LocalDate.of(2027, 4, 5), "清明");
        DATES.put(LocalDate.of(2027, 4, 20), "谷雨");
        DATES.put(LocalDate.of(2027, 5, 5), "立夏");
        DATES.put(LocalDate.of(2027, 5, 21), "小满");
        DATES.put(LocalDate.of(2027, 6, 6), "芒种");
        DATES.put(LocalDate.of(2027, 6, 21), "夏至");
        DATES.put(LocalDate.of(2027, 7, 7), "小暑");
        DATES.put(LocalDate.of(2027, 7, 23), "大暑");
        DATES.put(LocalDate.of(2027, 8, 7), "立秋");
        DATES.put(LocalDate.of(2027, 8, 23), "处暑");
        DATES.put(LocalDate.of(2027, 9, 8), "白露");
        DATES.put(LocalDate.of(2027, 9, 23), "秋分");
        DATES.put(LocalDate.of(2027, 10, 8), "寒露");
        DATES.put(LocalDate.of(2027, 10, 23), "霜降");
        DATES.put(LocalDate.of(2027, 11, 7), "立冬");
        DATES.put(LocalDate.of(2027, 11, 22), "小雪");
        DATES.put(LocalDate.of(2027, 12, 7), "大雪");
        DATES.put(LocalDate.of(2027, 12, 22), "冬至");

        // 2028
        DATES.put(LocalDate.of(2028, 1, 6), "小寒");
        DATES.put(LocalDate.of(2028, 1, 21), "大寒");
        DATES.put(LocalDate.of(2028, 2, 4), "立春");
        DATES.put(LocalDate.of(2028, 2, 19), "雨水");
        DATES.put(LocalDate.of(2028, 3, 5), "惊蛰");
        DATES.put(LocalDate.of(2028, 3, 20), "春分");
        DATES.put(LocalDate.of(2028, 4, 4), "清明");
        DATES.put(LocalDate.of(2028, 4, 19), "谷雨");
        DATES.put(LocalDate.of(2028, 5, 5), "立夏");
        DATES.put(LocalDate.of(2028, 5, 20), "小满");
        DATES.put(LocalDate.of(2028, 6, 5), "芒种");
        DATES.put(LocalDate.of(2028, 6, 21), "夏至");
        DATES.put(LocalDate.of(2028, 7, 7), "小暑");
        DATES.put(LocalDate.of(2028, 7, 22), "大暑");
        DATES.put(LocalDate.of(2028, 8, 7), "立秋");
        DATES.put(LocalDate.of(2028, 8, 22), "处暑");
        DATES.put(LocalDate.of(2028, 9, 7), "白露");
        DATES.put(LocalDate.of(2028, 9, 22), "秋分");
        DATES.put(LocalDate.of(2028, 10, 7), "寒露");
        DATES.put(LocalDate.of(2028, 10, 22), "霜降");
        DATES.put(LocalDate.of(2028, 11, 7), "立冬");
        DATES.put(LocalDate.of(2028, 11, 22), "小雪");
        DATES.put(LocalDate.of(2028, 12, 6), "大雪");
        DATES.put(LocalDate.of(2028, 12, 21), "冬至");
    }

    @Override
    public SolarTermVO getCurrentSolarTerm() {
        var entry = DATES.floorEntry(LocalDate.now());
        // 兜底：取第一条（理论上只在 2024 年以前触发）
        if (entry == null) {
            entry = DATES.firstEntry();
        }
        String name = entry.getValue();
        SolarTermDef def = META.get(name);
        LocalDate today = LocalDate.now();
        return new SolarTermVO()
                .setName(name)
                .setSolarDate(entry.getKey().toString())
                .setToday(today.toString())
                .setGradientFrom(def.gradientFrom())
                .setGradientTo(def.gradientTo())
                .setTagline(def.tagline())
                .setDescription(def.description());
    }
}
