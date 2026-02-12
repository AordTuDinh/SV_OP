package monster.task;

import org.quartz.*;

import static org.quartz.CronScheduleBuilder.cronSchedule;
import static org.quartz.CronScheduleBuilder.dailyAtHourAndMinute;
import static org.quartz.SimpleScheduleBuilder.simpleSchedule;

public class QuartzUtil {

    private static final String groupName = "grepgame";

    public static JobDetail getJob(Class clazz, String name) {
        return JobBuilder.newJob(clazz)
                .withIdentity(name, groupName)
                .build();
    }

    public static Trigger getTrigger1Second(String name) {
        return TriggerBuilder.newTrigger()
                .withIdentity(name, groupName)
                .startNow().withSchedule(simpleSchedule().withIntervalInSeconds(1).repeatForever())
                .build();
    }

    private static ScheduleBuilder<SimpleTrigger> getScheduleBuilder() {
        return simpleSchedule().repeatForever().withIntervalInSeconds(1);
    }

    public static Trigger getTriggerDaily(String name, int hour, int minute) {
        return TriggerBuilder.newTrigger()
                .withIdentity(name, groupName)
                .startNow().withSchedule(dailyAtHourAndMinute(hour, minute))
                .build();

    }
}
