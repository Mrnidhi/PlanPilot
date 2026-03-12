package com.soc.orchestrator.core;

import com.soc.orchestrator.agents.Agent;
import com.soc.orchestrator.agents.AgentResult;

import java.util.concurrent.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// thread pool for running tasks concurrently.
// using a bounded pool + bounded queue + CallerRunsPolicy
// so we get backpressure instead of OOM if too many tasks pile up.
public class TaskExecutor {
    private static final Logger log = LoggerFactory.getLogger(TaskExecutor.class);
    private final ExecutorService pool;

    public TaskExecutor(int poolSize) {
        this.pool = new ThreadPoolExecutor(
            poolSize / 2,
            poolSize,
            60L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(100),
            new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    public Future<AgentResult> submit(TaskNode task, Agent agent) {
        log.debug("submitting task {} to agent {}", task.getTaskId(), agent.getName());
        return pool.submit(() -> {
            try {
                return agent.execute(task.getInput());
            } catch (Exception e) {
                log.error("task {} failed: {}", task.getTaskId(), e.getMessage());
                return AgentResult.failed(e.getMessage(), 0);
            }
        });
    }

    public void shutdown() {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(30, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
