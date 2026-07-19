

import java.util.ArrayList;
import java.util.List;

public class SJF {

    private static final double EPSILON = 1e-9;

    /** A single process/job to be scheduled. */
    static class Job {
        final String processId;
        final double arrivalTime;
        final double burstTime;

        Double firstStartTime = null;
        Double completionTime = null;

        Job(String processId, double arrivalTime, double burstTime) {
            this.processId = processId;
            this.arrivalTime = arrivalTime;
            this.burstTime = burstTime;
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
        final double start;
        final double end;

        GanttSegment(String processId, double start, double end) {
            this.processId = processId;
            this.start = start;
            this.end = end;
        }
    }

    /**
     * Schedule {@code jobs} with non-preemptive SJF. Mutates each Job with
     * its firstStartTime / completionTime and returns the Gantt chart.
     */
    static List<GanttSegment> runSjf(List<Job> jobs) {
        if (jobs.isEmpty()) {
            throw new IllegalArgumentException("At least one process is required.");
        }
        for (Job job : jobs) {
            if (job.burstTime <= 0) {
                throw new IllegalArgumentException(job.processId + ": burst time must be positive.");
            }
            if (job.arrivalTime < 0) {
                throw new IllegalArgumentException(job.processId + ": arrival time cannot be negative.");
            }
        }

        List<Job> pending = new ArrayList<>(jobs);
        pending.sort((a, b) -> Double.compare(a.arrivalTime, b.arrivalTime)); // not-yet-arrived, arrival order
        List<Job> ready = new ArrayList<>(); // jobs that have arrived and are waiting to run
        int n = pending.size();
        int idx = 0;
        double clock = 0.0;
        List<GanttSegment> gantt = new ArrayList<>();

        while (idx < n || !ready.isEmpty()) {
            // Admit anyone who has arrived by `clock`
            while (idx < n && pending.get(idx).arrivalTime <= clock + EPSILON) {
                ready.add(pending.get(idx));
                idx++;
            }

            if (ready.isEmpty()) {
                clock = pending.get(idx).arrivalTime; // CPU idle, jump to next arrival
                continue;
            }

            // Pick the smallest remaining burst time among arrived jobs
            ready.sort((a, b) -> Double.compare(a.burstTime, b.burstTime));
            Job job = ready.remove(0);

            double start = clock;
            job.firstStartTime = start;
            clock += job.burstTime;
            job.completionTime = clock;
            gantt.add(new GanttSegment(job.processId, start, clock));
        }

        return gantt;
    }

    static void printReport(List<Job> jobs, List<GanttSegment> gantt) {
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
        // Classic textbook example:
        // P1(0,7) P2(2,4) P3(4,1) P4(5,4)
        // Expected Gantt: P1 0-7, P3 7-8, P2 8-12, P4 12-16
        List<Job> jobs = new ArrayList<>();
        jobs.add(new Job("P1", 0, 7));
        jobs.add(new Job("P2", 2, 4));
        jobs.add(new Job("P3", 4, 1));
        jobs.add(new Job("P4", 5, 4));

        List<GanttSegment> gantt = runSjf(jobs);
        printReport(jobs, gantt);
    }
}
