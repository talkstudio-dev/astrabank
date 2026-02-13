package com.enterprise.fileprocessing.service;

import com.enterprise.fileprocessing.job.DailyCustomerExportJob;
import com.enterprise.fileprocessing.job.FileCleanupJob;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.quartz.impl.matchers.GroupMatcher;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service for scheduling and managing Quartz jobs
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class QuartzSchedulerService {

    private final Scheduler scheduler;

    @PostConstruct
    public void scheduleJobs() {
        try {
            scheduleDailyExportJob();
            scheduleFileCleanupJob();
            log.info("All scheduled jobs have been configured successfully");
        } catch (SchedulerException e) {
            log.error("Error scheduling jobs", e);
        }
    }

    /**
     * Schedule daily customer export job
     * Runs every day at 2:00 AM
     */
    private void scheduleDailyExportJob() throws SchedulerException {
        JobDetail jobDetail = JobBuilder.newJob(DailyCustomerExportJob.class)
                .withIdentity("dailyCustomerExport", "export-jobs")
                .withDescription("Daily customer data export to CSV")
                .storeDurably()
                .build();

        // Cron: Every day at 2:00 AM
        CronTrigger trigger = TriggerBuilder.newTrigger()
                .withIdentity("dailyExportTrigger", "export-jobs")
                .withDescription("Trigger for daily customer export")
                .withSchedule(CronScheduleBuilder.cronSchedule("0 0 2 * * ?"))
                .build();

        if (scheduler.checkExists(jobDetail.getKey())) {
            scheduler.deleteJob(jobDetail.getKey());
        }

        scheduler.scheduleJob(jobDetail, trigger);
        log.info("Scheduled daily customer export job - runs daily at 2:00 AM");
    }

    /**
     * Schedule file cleanup job
     * Runs every Sunday at 3:00 AM
     */
    private void scheduleFileCleanupJob() throws SchedulerException {
        JobDetail jobDetail = JobBuilder.newJob(FileCleanupJob.class)
                .withIdentity("fileCleanup", "maintenance-jobs")
                .withDescription("Archive and cleanup old processed files")
                .storeDurably()
                .build();

        // Cron: Every Sunday at 3:00 AM
        CronTrigger trigger = TriggerBuilder.newTrigger()
                .withIdentity("cleanupTrigger", "maintenance-jobs")
                .withDescription("Trigger for file cleanup")
                .withSchedule(CronScheduleBuilder.cronSchedule("0 0 3 ? * SUN"))
                .build();

        if (scheduler.checkExists(jobDetail.getKey())) {
            scheduler.deleteJob(jobDetail.getKey());
        }

        scheduler.scheduleJob(jobDetail, trigger);
        log.info("Scheduled file cleanup job - runs every Sunday at 3:00 AM");
    }

    /**
     * Schedule a one-time job to run immediately
     */
    public void scheduleImmediateExport() throws SchedulerException {
        JobDetail jobDetail = JobBuilder.newJob(DailyCustomerExportJob.class)
                .withIdentity("immediateExport_" + System.currentTimeMillis(), "adhoc-jobs")
                .withDescription("Immediate customer export")
                .build();

        SimpleTrigger trigger = (SimpleTrigger) TriggerBuilder.newTrigger()
                .withIdentity("immediateTrigger_" + System.currentTimeMillis(), "adhoc-jobs")
                .startNow()
                .build();

        scheduler.scheduleJob(jobDetail, trigger);
        log.info("Scheduled immediate export job");
    }

    /**
     * Pause a scheduled job
     */
    public void pauseJob(String jobName, String groupName) throws SchedulerException {
        JobKey jobKey = JobKey.jobKey(jobName, groupName);
        scheduler.pauseJob(jobKey);
        log.info("Paused job: {}.{}", groupName, jobName);
    }

    /**
     * Resume a paused job
     */
    public void resumeJob(String jobName, String groupName) throws SchedulerException {
        JobKey jobKey = JobKey.jobKey(jobName, groupName);
        scheduler.resumeJob(jobKey);
        log.info("Resumed job: {}.{}", groupName, jobName);
    }

    /**
     * Delete a scheduled job
     */
    public void deleteJob(String jobName, String groupName) throws SchedulerException {
        JobKey jobKey = JobKey.jobKey(jobName, groupName);
        scheduler.deleteJob(jobKey);
        log.info("Deleted job: {}.{}", groupName, jobName);
    }

    /**
     * Get all scheduled jobs
     */
    public void listAllJobs() throws SchedulerException {
        for (String groupName : scheduler.getJobGroupNames()) {
            for (JobKey jobKey : scheduler.getJobKeys(GroupMatcher.jobGroupEquals(groupName))) {
                String jobName = jobKey.getName();
                String jobGroup = jobKey.getGroup();
                
                List<Trigger> triggers = (List<Trigger>) scheduler.getTriggersOfJob(jobKey);
                for (Trigger trigger : triggers) {
                    log.info("Job: {}.{}, Next Fire Time: {}", 
                        jobGroup, jobName, trigger.getNextFireTime());
                }
            }
        }
    }
}
