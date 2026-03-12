package com.soc.orchestrator.core;

import com.soc.orchestrator.agents.*;
import com.soc.orchestrator.exceptions.*;
import com.soc.orchestrator.observers.WorkflowObserver;
import com.soc.orchestrator.state.*;

import java.util.*;
import java.util.concurrent.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// the main workflow engine. takes a DAG definition, topo-sorts it
// into layers, then runs each layer in parallel using the thread pool.
// layers respect dependencies -- a task won't run until all its
// dependencies (previous layer) have completed.
public class WorkflowEngine {
    private static final Logger log = LoggerFactory.getLogger(WorkflowEngine.class);

    private final TaskExecutor executor;
    private final AgentRegistry registry;
    private final List<WorkflowObserver> observers;

    public WorkflowEngine(TaskExecutor executor, AgentRegistry registry) {
        this.executor = executor;
        this.registry = registry;
        this.observers = new ArrayList<>();
    }

    public void addObserver(WorkflowObserver observer) {
        observers.add(observer);
    }

    public Map<String, AgentResult> execute(WorkflowDefinition workflow) {
        log.info("starting workflow: {}", workflow.getName());
        notifyStarted(workflow.getName());

        // validate all agents exist
        for (TaskNode task : workflow.getTasks()) {
            if (!registry.has(task.getAgentType())) {
                throw new WorkflowException("no agent for type: " + task.getAgentType());
            }
        }

        // topo sort into parallelizable layers
        List<List<TaskNode>> layers = topologicalSort(workflow);
        log.info("workflow has {} layers", layers.size());

        Map<String, AgentResult> results = new HashMap<>();

        for (int i = 0; i < layers.size(); i++) {
            List<TaskNode> layer = layers.get(i);
            log.info("executing layer {} ({} tasks)", i, layer.size());

            // submit all tasks in this layer concurrently
            Map<String, Future<AgentResult>> futures = new LinkedHashMap<>();
            for (TaskNode task : layer) {
                // merge dependency outputs into task input
                Map<String, Object> ctx = new HashMap<>(task.getInput());
                for (String dep : task.getDependsOn()) {
                    if (results.containsKey(dep) && results.get(dep).isSuccess()) {
                        ctx.putAll(results.get(dep).getOutputs());
                    }
                }

                // create a new task node with merged context
                TaskNode merged = new TaskNode(
                    task.getTaskId(), task.getAgentType(), ctx,
                    task.getDependsOn(), task.getTimeoutMs()
                );

                Agent agent = registry.get(task.getAgentType());
                futures.put(task.getTaskId(), executor.submit(merged, agent));
            }

            // wait for all tasks in this layer
            for (var entry : futures.entrySet()) {
                String taskId = entry.getKey();
                try {
                    AgentResult result = entry.getValue().get(
                        layer.get(0).getTimeoutMs(), TimeUnit.MILLISECONDS
                    );
                    results.put(taskId, result);

                    if (result.isSuccess()) {
                        notifyTaskCompleted(taskId, result);
                    } else {
                        notifyTaskFailed(taskId, result.getErrorMessage());
                        throw new WorkflowException("task " + taskId + " failed: " + result.getErrorMessage());
                    }
                } catch (TimeoutException e) {
                    notifyTaskFailed(taskId, "timeout");
                    throw new AgentTimeoutException(taskId, layer.get(0).getTimeoutMs());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new WorkflowException("workflow interrupted", e);
                } catch (ExecutionException e) {
                    throw new WorkflowException("task " + taskId + " threw exception", e);
                }
            }
        }

        log.info("workflow {} completed successfully", workflow.getName());
        notifyCompleted(workflow.getName());
        return results;
    }

    // kahn's algorithm -- groups tasks into layers where each layer
    // only depends on tasks from previous layers. tasks within a
    // layer can run in parallel since they don't depend on each other.
    private List<List<TaskNode>> topologicalSort(WorkflowDefinition workflow) {
        Map<String, TaskNode> taskMap = new LinkedHashMap<>();
        Map<String, Integer> inDegree = new HashMap<>();
        Map<String, Set<String>> dependents = new HashMap<>();

        for (TaskNode task : workflow.getTasks()) {
            taskMap.put(task.getTaskId(), task);
            inDegree.put(task.getTaskId(), task.getDependsOn().size());
            for (String dep : task.getDependsOn()) {
                dependents.computeIfAbsent(dep, k -> new HashSet<>()).add(task.getTaskId());
            }
        }

        List<List<TaskNode>> layers = new ArrayList<>();
        Queue<String> ready = new LinkedList<>();

        // start with tasks that have no dependencies
        for (var entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) ready.add(entry.getKey());
        }

        int processed = 0;
        while (!ready.isEmpty()) {
            List<TaskNode> layer = new ArrayList<>();
            int size = ready.size();
            for (int i = 0; i < size; i++) {
                String id = ready.poll();
                layer.add(taskMap.get(id));
                processed++;

                if (dependents.containsKey(id)) {
                    for (String dep : dependents.get(id)) {
                        int newDegree = inDegree.get(dep) - 1;
                        inDegree.put(dep, newDegree);
                        if (newDegree == 0) ready.add(dep);
                    }
                }
            }
            layers.add(layer);
        }

        if (processed != taskMap.size()) {
            throw new WorkflowException("cycle detected in workflow DAG");
        }

        return layers;
    }

    private void notifyStarted(String name) {
        observers.forEach(o -> o.onWorkflowStarted(name));
    }

    private void notifyCompleted(String name) {
        observers.forEach(o -> o.onWorkflowCompleted(name));
    }

    private void notifyTaskCompleted(String taskId, AgentResult result) {
        observers.forEach(o -> o.onTaskCompleted(taskId, result));
    }

    private void notifyTaskFailed(String taskId, String error) {
        observers.forEach(o -> o.onTaskFailed(taskId, error));
    }
}
