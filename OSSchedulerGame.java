import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

public class OSSchedulerGame {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SchedulerFrame().setVisible(true));
    }
}

class Process {
    String pid;
    int arrival;
    int burst;
    int priority;

    // runtime fields
    int remaining;
    int startTime = -1;
    int finishTime = -1;

    Process(String pid, int arrival, int burst, int priority) {
        this.pid = pid;
        this.arrival = arrival;
        this.burst = burst;
        this.remaining = burst;
        this.priority = priority;
    }

    Process copy() {
        Process p = new Process(pid, arrival, burst, priority);
        p.remaining = remaining;
        p.startTime = startTime;
        p.finishTime = finishTime;
        return p;
    }
}

class GanttEntry {
    String pid;
    int start;
    int end;
    Color color;

    GanttEntry(String pid, int start, int end, Color color) {
        this.pid = pid;
        this.start = start;
        this.end = end;
        this.color = color;
    }
}

class SchedulerFrame extends JFrame {
    private DefaultTableModel tableModel;
    private JTable table;
    private JComboBox<String> algoBox;
    private JTextField quantumField;
    private GanttPanel ganttPanel;
    private JLabel statsLabel;

    SchedulerFrame() {
        setTitle("OS Scheduling Game — FCFS, SJF, Priority, RR (Gantt)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);
        initUI();
    }

    private void initUI() {
        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));

        // Process input
        JPanel input = new JPanel(new GridLayout(0, 2, 6,6));
        input.setBorder(BorderFactory.createTitledBorder("Add Process"));
        JTextField pidField = new JTextField("P1");
        JTextField arrivalField = new JTextField("0");
        JTextField burstField = new JTextField("5");
        JTextField priorityField = new JTextField("1");
        JButton addBtn = new JButton("Add");

        input.add(new JLabel("PID:")); input.add(pidField);
        input.add(new JLabel("Arrival time:")); input.add(arrivalField);
        input.add(new JLabel("Burst time:")); input.add(burstField);
        input.add(new JLabel("Priority (lower = higher):")); input.add(priorityField);
        input.add(new JLabel()); input.add(addBtn);

        left.add(input, BorderLayout.NORTH);

        // Table
        String[] cols = {"PID","Arrival","Burst","Priority"};
        tableModel = new DefaultTableModel(cols,0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        left.add(new JScrollPane(table), BorderLayout.CENTER);

        // Controls
        JPanel controls = new JPanel(new GridLayout(0,2,6,6));
        controls.setBorder(BorderFactory.createTitledBorder("Simulation Controls"));
        algoBox = new JComboBox<>(new String[]{"FCFS","SJF (non-preemptive)","Priority (non-preemptive)","Round Robin"});
        quantumField = new JTextField("2");
        JButton runBtn = new JButton("Run");
        JButton clearBtn = new JButton("Clear Processes");

        controls.add(new JLabel("Algorithm:")); controls.add(algoBox);
        controls.add(new JLabel("Quantum (RR):")); controls.add(quantumField);
        controls.add(runBtn); controls.add(clearBtn);

        left.add(controls, BorderLayout.SOUTH);

        // Right panel: Gantt + stats
        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        ganttPanel = new GanttPanel();
        ganttPanel.setPreferredSize(new Dimension(600,300));
        right.add(new JScrollPane(ganttPanel), BorderLayout.CENTER);

        statsLabel = new JLabel(" ");
        statsLabel.setVerticalAlignment(SwingConstants.TOP);
        right.add(statsLabel, BorderLayout.SOUTH);

        getContentPane().setLayout(new GridLayout(1,2));
        getContentPane().add(left);
        getContentPane().add(right);

        // Add sample processes
        addSampleProcesses();

        // Actions
        addBtn.addActionListener(e -> {
            try {
                String pid = pidField.getText().trim();
                int arr = Integer.parseInt(arrivalField.getText().trim());
                int burst = Integer.parseInt(burstField.getText().trim());
                int pr = Integer.parseInt(priorityField.getText().trim());
                if (pid.isEmpty() || burst <= 0 || arr < 0) throw new NumberFormatException();
                tableModel.addRow(new Object[]{pid, arr, burst, pr});
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Invalid input. Arrival >=0, burst>0, priority integer.");
            }
        });

        clearBtn.addActionListener(e -> tableModel.setRowCount(0));

        runBtn.addActionListener(e -> runSimulation());
    }

    private void addSampleProcesses() {
        tableModel.addRow(new Object[]{"P1",0,5,2});
        tableModel.addRow(new Object[]{"P2",2,3,1});
        tableModel.addRow(new Object[]{"P3",4,1,3});
        tableModel.addRow(new Object[]{"P4",6,7,2});
    }

    private void runSimulation() {
        List<Process> processes = new ArrayList<>();
        for (int i=0;i<tableModel.getRowCount();i++){
            String pid = tableModel.getValueAt(i,0).toString();
            int arr = Integer.parseInt(tableModel.getValueAt(i,1).toString());
            int burst = Integer.parseInt(tableModel.getValueAt(i,2).toString());
            int pr = Integer.parseInt(tableModel.getValueAt(i,3).toString());
            processes.add(new Process(pid, arr, burst, pr));
        }
        if (processes.isEmpty()) { JOptionPane.showMessageDialog(this, "Add at least one process."); return; }

        String algo = (String) algoBox.getSelectedItem();
        int quantum = 2;
        try { quantum = Integer.parseInt(quantumField.getText().trim()); if (quantum<=0) quantum=2; } catch (NumberFormatException ex) { quantum=2; }

        List<GanttEntry> gantt = Scheduler.schedule(processes, algo, quantum);
        ganttPanel.setGantt(gantt);
        ganttPanel.repaint();

        // compute stats
        Map<String, Process> finalMap = new HashMap<>();
        for (Process p : processes) finalMap.put(p.pid, p);
        // After scheduling, processes in list may have start/finish updated in copies; scheduler updates copies and returns gantt entries. We need to recompute waiting/turnaround using gantt entries.
        Map<String, Integer> start = new HashMap<>();
        Map<String, Integer> finish = new HashMap<>();
        for (GanttEntry ge : gantt) {
            if (!start.containsKey(ge.pid)) start.put(ge.pid, ge.start);
            finish.put(ge.pid, ge.end);
        }
        StringBuilder sb = new StringBuilder("<html>");
        sb.append("<b>Algorithm:</b> ").append(algo).append("<br>");
        double totalWT=0, totalTAT=0;
        int n=processes.size();
        sb.append("<table>");
        sb.append("<tr><th>PID</th><th>Arrival</th><th>Burst</th><th>Start</th><th>Finish</th><th>Waiting</th><th>Turnaround</th></tr>");
        for (Process p: processes) {
            int s = start.getOrDefault(p.pid, -1);
            int f = finish.getOrDefault(p.pid, -1);
            int wt = (s==-1||f==-1)?0: s - p.arrival;
            int tat = (s==-1||f==-1)?0: f - p.arrival;
            totalWT += wt; totalTAT += tat;
            sb.append(String.format("<tr><td>%s</td><td>%d</td><td>%d</td><td>%d</td><td>%d</td><td>%d</td><td>%d</td></tr>", p.pid, p.arrival, p.burst, s, f, wt, tat));
        }
        sb.append("</table>");
        sb.append(String.format("<br><b>Average Waiting Time:</b> %.2f &nbsp;&nbsp; <b>Average Turnaround:</b> %.2f", totalWT/n, totalTAT/n));
        sb.append("</html>");
        statsLabel.setText(sb.toString());
    }
}

class GanttPanel extends JPanel {
    private List<GanttEntry> gantt = new ArrayList<>();
    private Map<String, Color> colorMap = new HashMap<>();

    void setGantt(List<GanttEntry> g) {
        this.gantt = g;
        colorMap.clear();
        Random rnd = new Random(0);
        for (GanttEntry ge : g) {
            colorMap.putIfAbsent(ge.pid, new Color(rnd.nextInt(200)+20, rnd.nextInt(200)+20, rnd.nextInt(200)+20));
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 40;
        int h = getHeight() - 40;
        g2.setColor(Color.WHITE);
        g2.fillRect(0,0,getWidth(),getHeight());

        if (gantt == null || gantt.isEmpty()) {
            g2.setColor(Color.DARK_GRAY);
            g2.drawString("No Gantt chart to display — run a simulation.", 20, 20);
            return;
        }

        int minStart = Integer.MAX_VALUE, maxEnd = Integer.MIN_VALUE;
        for (GanttEntry ge : gantt) { minStart = Math.min(minStart, ge.start); maxEnd = Math.max(maxEnd, ge.end); }
        int total = Math.max(1, maxEnd - minStart);

        int x0 = 20, y0 = 20, barHeight = 40;
        // Draw timeline axis
        g2.setColor(Color.BLACK);
        g2.drawLine(x0, y0 + barHeight + 10, x0 + w, y0 + barHeight + 10);

        // draw each entry
        for (GanttEntry ge : gantt) {
            int sx = x0 + (int) ((long)(ge.start - minStart) * w / total);
            int ex = x0 + (int) ((long)(ge.end - minStart) * w / total);
            int width = Math.max(2, ex - sx);
            Color c = colorMap.getOrDefault(ge.pid, ge.color==null?Color.LIGHT_GRAY:ge.color);
            g2.setColor(c);
            g2.fillRect(sx, y0, width, barHeight);
            g2.setColor(Color.BLACK);
            g2.drawRect(sx, y0, width, barHeight);
            // label
            g2.drawString(ge.pid + " (" + ge.start + "-" + ge.end + ")", sx + 4, y0 + barHeight/2 + 5);
        }

        // ticks
        for (int t = minStart; t <= maxEnd; t++) {
            int tx = x0 + (int) ((long)(t - minStart) * w / total);
            g2.drawLine(tx, y0 + barHeight + 6, tx, y0 + barHeight + 14);
            g2.drawString(String.valueOf(t), tx-6, y0 + barHeight + 30);
        }
    }
}

class Scheduler {
    // returns list of Gantt entries
    public static List<GanttEntry> schedule(List<Process> procs, String algo, int quantum) {
        // deep copy processes so UI list stays unchanged
        List<Process> processes = new ArrayList<>();
        for (Process p : procs) processes.add(p.copy());

        List<GanttEntry> gantt = new ArrayList<>();
        Random rnd = new Random(0);

        switch (algo) {
            case "FCFS":
                processes.sort(Comparator.comparingInt(p -> p.arrival));
                int time = 0;
                for (Process p : processes) {
                    if (time < p.arrival) time = p.arrival;
                    int start = time;
                    int end = start + p.burst;
                    gantt.add(new GanttEntry(p.pid, start, end, new Color(rnd.nextInt(200), rnd.nextInt(200), rnd.nextInt(200))));
                    p.startTime = start; p.finishTime = end;
                    time = end;
                }
                break;
            case "SJF (non-preemptive)":
                // non-preemptive SJF: at each time select arrived process with smallest burst
                time = 0;
                List<Process> remain = new ArrayList<>(processes);
                remain.sort(Comparator.comparingInt(p -> p.arrival));
                while (!remain.isEmpty()) {
                    // get available
                    List<Process> avail = new ArrayList<>();
                    for (Process p : remain) if (p.arrival <= time) avail.add(p);
                    if (avail.isEmpty()) {
                        time = Math.max(time, remain.get(0).arrival);
                        continue;
                    }
                    avail.sort(Comparator.comparingInt(p -> p.burst));
                    Process pick = avail.get(0);
                    int start = time;
                    int end = start + pick.burst;
                    gantt.add(new GanttEntry(pick.pid, start, end, new Color(rnd.nextInt(200), rnd.nextInt(200), rnd.nextInt(200))));
                    pick.startTime = start; pick.finishTime = end;
                    time = end;
                    remain.remove(pick);
                }
                break;
            case "Priority (non-preemptive)":
                time = 0;
                remain = new ArrayList<>(processes);
                remain.sort(Comparator.comparingInt(p -> p.arrival));
                while (!remain.isEmpty()) {
                    List<Process> avail = new ArrayList<>();
                    for (Process p : remain) if (p.arrival <= time) avail.add(p);
                    if (avail.isEmpty()) {
                        time = Math.max(time, remain.get(0).arrival);
                        continue;
                    }
                    avail.sort(Comparator.comparingInt(p -> p.priority));
                    Process pick = avail.get(0);
                    int start = time;
                    int end = start + pick.burst;
                    gantt.add(new GanttEntry(pick.pid, start, end, new Color(rnd.nextInt(200), rnd.nextInt(200), rnd.nextInt(200))));
                    pick.startTime = start; pick.finishTime = end;
                    time = end;
                    remain.remove(pick);
                }
                break;
            case "Round Robin":
                // preemptive
                int t = 0;
                Map<String, Process> map = new LinkedHashMap<>();
                List<Process> list = new ArrayList<>(processes);
                // sort by arrival
                list.sort(Comparator.comparingInt(p -> p.arrival));
                Queue<Process> q = new ArrayDeque<>();
                int idx = 0; // index into list
                while (true) {
                    // enqueue arrived
                    while (idx < list.size() && list.get(idx).arrival <= t) { q.add(list.get(idx)); idx++; }
                    if (q.isEmpty()) {
                        if (idx < list.size()) { t = list.get(idx).arrival; continue; }
                        else break; // done
                    }
                    Process cur = q.poll();
                    if (cur.startTime == -1) cur.startTime = t;
                    int exec = Math.min(quantum, cur.remaining);
                    int start = t; int end = t + exec;
                    gantt.add(new GanttEntry(cur.pid, start, end, new Color(rnd.nextInt(200), rnd.nextInt(200), rnd.nextInt(200))));
                    cur.remaining -= exec;
                    t = end;
                    // enqueue newly arrived during execution
                    while (idx < list.size() && list.get(idx).arrival <= t) { q.add(list.get(idx)); idx++; }
                    if (cur.remaining > 0) q.add(cur); else cur.finishTime = t;
                }
                break;
            default:
                // fallback to FCFS
                return schedule(procs, "FCFS", quantum);
        }

        return gantt;
    }
}
