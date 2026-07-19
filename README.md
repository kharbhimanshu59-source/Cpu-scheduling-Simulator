# CPU Scheduling Algorithms — Java Edition

Four independent, dependency-free Java files, one per algorithm — direct
ports of the original Python scripts. Each file is self-contained (its
own `Job` and `GanttSegment` inner classes, its own scheduling method)
and has a `main()` that runs a worked example.

| File                      | Algorithm                                  |
|---------------------------|---------------------------------------------|
| `FCFS.java`                | First-Come, First-Served                    |
| `SJF.java`                 | Shortest Job (Next) First (non-preemptive)  |
| `PriorityScheduling.java`  | Priority Scheduling (non-preemptive)        |
| `RoundRobin.java`          | Round Robin (preemptive)                    |

## Run

```bash
java FCFS.java
java SJF.java
java PriorityScheduling.java
java RoundRobin.java
```

(Java 11+ can run a `.java` file directly. If you prefer the classic
compile step: `javac FCFS.java && java FCFS`, etc.)

Each prints a Gantt chart and a per-process metrics table (arrival,
burst, completion, turnaround, waiting, response) plus the averages —
output verified to match the original Python scripts exactly.

## index.html

The simulator UI (`index.html`) already used only HTML, CSS, and
JavaScript — it never depended on the Python files, so it's included
unchanged. Its embedded JS engine implements the same FCFS/SJF/
Priority/Round-Robin logic as the Java files here, so both stay in
sync with the same behavior.

## Conventions & correctness

- All four algorithms run on one simulated clock: a process is only
  eligible once `clock >= arrivalTime`; if nothing is ready yet, the
  clock jumps forward to the next arrival (CPU idles).
- `waitingTime = turnaroundTime - burstTime`,
  `turnaroundTime = completionTime - arrivalTime`,
  `responseTime = firstStartTime - arrivalTime`.
- Priority Scheduling convention: **lower number = more urgent**
  (priority 1 runs before priority 5).
- Round Robin: a newly-arrived process is enqueued *before* a
  just-preempted process goes back to the tail.
