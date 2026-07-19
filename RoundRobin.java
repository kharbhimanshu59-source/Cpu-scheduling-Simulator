
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class RoundRobin {

    private static final double EPSILON = 1e-9;

    /** A single process/job to be scheduled. */
    static class Job {
        final String processId;
        final double arrivalTime;
        final double burstTime;

        double remainingBurstTime;
        Double firstStartTime = null;
        Double completionTime = null;

        Job(String processId, double arrivalTime, double burstTime) {
            this.processId = processId;
            this.arrivalTime = arrivalTime;
            this.burstTime = burstTime;
            this.remainingBurstTime = burstTime;
        }

        double turnaroundTime() {
            return completionTime - arrivalTime;
        }

        double waitingTime() {
            return turnaroundTime() - burstTime;
        }

        double responseTime() {
            return firstStartTime - arrivalTime;
        }
    }

    /** One contiguous slice of CPU time assigned to a single process. */
    static class GanttSegment {
        final String processId;
        double start;
        double end;

        GanttSegment(String processId, double start, double end) {
            this.processId = processId;
            this.start = start;
            this.end = end;
        }
    }

    /**
     * Schedule {@code jobs} with preemptive Round Robin using {@code quantum}.
     * Mutates each Job with its firstStartTime / completionTime and
     * returns the Gantt chart.
     */
    static List<GanttSegment> runRoundRobin(List<Job> jobs, double quantum) {
        if (jobs.isEmpty()) {
            throw new IllegalArgumentException("At least one process is required.");
        }
        if (quantum <= 0) {
            throw new IllegalArgumentException("Time quantum must be positive.");
        }
        for (Job job : jobs) {
            if (job.burstTime <= 0) {
                throw new IllegalArgumentException(job.processId + ": burst time must be positive.");
            }
            if (job.arrivalTime < 0) {
                throw new IllegalArgumentException(job.processId + ": arrival time cannot be negative.");
            }
        }

        List<Job> arrivals = new ArrayList<>(jobs);
        arrivals.sort((a, b) -> Double.compare(a.arrivalTime, b.arrivalTime));
        int n = arrivals.size();

        // idx is mutable across the admitArrivals helper, so wrap it in a 1-element array.
        int[] idx = {0};
        Deque<Job> queue = new ArrayDeque<>();
        double[] clock = {0.0};
        List<GanttSegment> gantt = new ArrayList<>();

        Runnable admitAtClock = () -> {
            while (idx[0] < n && arrivals.get(idx[0]).arrivalTime <= clock[0] + EPSILON) {
                queue.addLast(arrivals.get(idx[0]));
                idx[0]++;
            }
        };

        admitAtClock.run();
        if (queue.isEmpty() && idx[0] < n) {
            clock[0] = arrivals.get(idx[0]).arrivalTime;
            admitAtClock.run();
        }

        while (!queue.isEmpty()) {
            Job job = queue.pollFirst();
            if (job.firstStartTime == null) {
                job.firstStartTime = clock[0];
            }

            double runTime = Math.min(quantum, job.remainingBurstTime);
            double start = clock[0];
            clock[0] += runTime;
            job.remainingBurstTime -= runTime;

            // Merge with the previous Gantt segment if the same process runs
            // back-to-back (e.g. it was the only job left in the queue).
            GanttSegment last = gantt.isEmpty() ? null : gantt.get(gantt.size() - 1);
            if (last != null && last.processId.equals(job.processId) && Math.abs(last.end - start) < EPSILON) {
                last.end = clock[0];
            } else {
                gantt.add(new GanttSegment(job.processId, start, clock[0]));
            }

            admitAtClock.run(); // newly-arrived jobs join the queue first

            if (job.remainingBurstTime > EPSILON) {
                queue.addLast(job); // preempted job goes to the tail, after new arrivals
            } else {
                job.completionTime = clock[0];
            }

            if (queue.isEmpty() && idx[0] < n) {
                clock[0] = Math.max(clock[0], arrivals.get(idx[0]).arrivalTime);
                admitAtClock.run();
            }
        }

        return gantt;
    }

    static void printReport(List<Job> jobs, List<GanttSegment> gantt, double quantum) {
        System.out.printf("Time quantum: %s%n", fmt(quantum));
        System.out.println("Gantt chart:");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < gantt.size(); i++) {
            GanttSegment s = gantt.get(i);
            if (i > 0) sb.append(" | ");
            sb.append(String.format("%s [%s-%s]", s.processId, fmt(s.start), fmt(s.end)));
        }
        System.out.println(sb);
        System.out.println();

        System.out.printf("%-6s%9s%8s%12s%12s%9s%10s%n",
                "PID", "Arrival", "Burst", "Completion", "Turnaround", "Waiting", "Response");

        List<Job> sorted = new ArrayList<>(jobs);
        sorted.sort((a, b) -> a.processId.compareTo(b.processId));
        for (Job j : sorted) {
            System.out.printf("%-6s%9s%8s%12s%12s%9s%10s%n",
                    j.processId, fmt(j.arrivalTime), fmt(j.burstTime),
                    fmt(j.completionTime), fmt(j.turnaroundTime()),
                    fmt(j.waitingTime()), fmt(j.responseTime()));
        }

        int n = jobs.size();
        double avgWait = jobs.stream().mapToDouble(Job::waitingTime).sum() / n;
        double avgTurnaround = jobs.stream().mapToDouble(Job::turnaroundTime).sum() / n;
        double avgResponse = jobs.stream().mapToDouble(Job::responseTime).sum() / n;

        System.out.println();
        System.out.printf("Average waiting time:    %.2f%n", avgWait);
        System.out.printf("Average turnaround time: %.2f%n", avgTurnaround);
        System.out.printf("Average response time:   %.2f%n", avgResponse);
    }

    private static String fmt(double v) {
        if (v == Math.rint(v) && !Double.isInfinite(v)) {
            return String.valueOf((long) v);
        }
        return String.valueOf(v);
    }

    public static void main(String[] args) {
        // Classic textbook example: P1(0,24) P2(0,3) P3(0,3), quantum=4
        // Expected waiting times: P1=6, P2=4, P3=7
        List<Job> jobs = new ArrayList<>();
        jobs.add(new Job("P1", 0, 24));
        jobs.add(new Job("P2", 0, 3));
        jobs.add(new Job("P3", 0, 3));

        double quantum = 4;
        List<GanttSegment> gantt = runRoundRobin(jobs, quantum);
        printReport(jobs, gantt, quantum);
    }
}
