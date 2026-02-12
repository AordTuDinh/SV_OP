package monster.task.worker;

import grep.log.Logs;
import grep.log.slib_Logger;
import monster.task.MainTask;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class JobCounter implements Job {

    protected void startingJob() {
        MainTask.jobCounter.incrementAndGet();
    }

    protected void endingJob() {
        MainTask.jobCounter.decrementAndGet();
    }

    protected abstract void executeJob();

    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        if (!MainTask.isShutdown) {
            startingJob();
            try {
                executeJob();
            } catch (Exception ex) {
                Logs.error(ex);
            }
            endingJob();
        }
    }

    protected static Logger getFailLogger() {
        return LoggerFactory.getLogger("DBFAIL");
    }

    protected static Logger getLogger() {
        return slib_Logger.root();
    }
}
