package com.bloodlink.ui.hospital;

import com.bloodlink.dao.BloodUnitDao;
import com.bloodlink.dao.PatientDao;
import com.bloodlink.dao.WorkRequestDao;
import com.bloodlink.model.BloodType;
import com.bloodlink.model.Enterprise;
import com.bloodlink.model.workqueue.RequestStatus;
import com.bloodlink.model.workqueue.RequestType;
import com.bloodlink.model.workqueue.WorkRequest;
import com.bloodlink.service.Session;
import com.bloodlink.service.WorkflowService;
import com.bloodlink.ui.components.BarChartPanel;
import com.bloodlink.ui.components.Card;
import com.bloodlink.ui.components.DataTable;
import com.bloodlink.ui.components.DonutChartPanel;
import com.bloodlink.ui.components.Fmt;
import com.bloodlink.ui.components.ListTableModel;
import com.bloodlink.ui.components.StatCard;
import com.bloodlink.ui.components.StatusColors;
import com.bloodlink.ui.components.UiTheme;
import com.bloodlink.ui.components.WorkAreaPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JPanel;

/** Hospital admin overview: approvals waiting, orders in flight, partner blood-bank stock. */
public class HospitalDashboardPanel extends WorkAreaPanel {

    private final WorkRequestDao requests = new WorkRequestDao();
    private final PatientDao patients = new PatientDao();
    private final BloodUnitDao units = new BloodUnitDao();
    private final WorkflowService workflow = new WorkflowService();

    private final StatCard pending = new StatCard("Approvals waiting", UiTheme.WARNING);
    private final StatCard orders = new StatCard("Open supply orders", UiTheme.INFO);
    private final StatCard transit = new StatCard("Deliveries in transit", new Color(0x6A, 0x1B, 0x9A));
    private final StatCard patientCount = new StatCard("Patients", UiTheme.SUCCESS);
    private final DonutChartPanel statusChart = new DonutChartPanel();
    private final BarChartPanel stockChart = new BarChartPanel(UiTheme.PRIMARY);
    private final ListTableModel<WorkRequest> model = new ListTableModel<>();

    public HospitalDashboardPanel(Session session) {
        super(session, "Hospital Dashboard", session.getEnterpriseName() + " — blood supply at a glance");
        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        kpis.add(pending);
        kpis.add(orders);
        kpis.add(transit);
        kpis.add(patientCount);
        JPanel charts = new JPanel(new GridLayout(1, 2, 14, 0));
        charts.setOpaque(false);
        charts.add(new Card("Our work requests by status", statusChart));
        stockChart.setEmptyText("No units available in partner blood banks");
        charts.add(new Card("Units available at partner blood banks (by type)", stockChart));
        charts.setPreferredSize(new Dimension(0, 280));
        model.column("#", WorkRequest::getId).column("Patient", r -> Fmt.text(r.getPatientName()))
                .column("Request", WorkRequest::getSummary).column("Doctor", r -> Fmt.text(r.getSenderName()))
                .column("Urgency", WorkRequest::getUrgency).column("Status", WorkRequest::getStatus)
                .column("Updated", r -> Fmt.dateTime(r.getUpdatedAt()));
        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        top.add(kpis, BorderLayout.NORTH);
        top.add(charts, BorderLayout.CENTER);
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);
        content.add(top, BorderLayout.NORTH);
        content.add(new Card("Latest patient blood requests", new DataTable<>(model).inScrollPane()), BorderLayout.CENTER);
        setBody(content);
    }

    @Override
    protected void reload() {
        int org = session.getOrganizationId();
        java.util.List<WorkRequest> patientRequests = workflow.incoming(session, RequestType.PATIENT_BLOOD_REQUEST);
        pending.setValue(patientRequests.stream().filter(r -> r.getStatus() == RequestStatus.PENDING).count());
        orders.setValue(requests.countOpenFromOrg(org, RequestType.BLOOD_SUPPLY_REQUEST));
        transit.setValue(requests.countOpenToOrg(org, RequestType.BLOOD_DELIVERY_REQUEST));
        patientCount.setValue(patients.countByEnterprise(session.getEnterpriseId()));

        Map<String, Integer> byStatus = new LinkedHashMap<>();
        Map<String, Color> colors = new LinkedHashMap<>();
        requests.countByStatus(session.getEnterpriseId()).forEach((k, v) -> {
            RequestStatus s = RequestStatus.valueOf(k);
            byStatus.put(s.toString(), v);
            colors.put(s.toString(), StatusColors.colorFor(s));
        });
        statusChart.setData(byStatus, colors);

        Map<String, Integer> stock = new LinkedHashMap<>();
        for (BloodType t : BloodType.values()) {
            stock.put(t.getLabel(), 0);
        }
        for (Enterprise bank : workflow.bloodBanksFor(session)) {
            units.countAvailableByBloodType(bank.getId()).forEach((k, v) ->
                    stock.merge(BloodType.valueOf(k).getLabel(), v, Integer::sum));
        }
        stockChart.setData(stock);
        model.setRows(patientRequests.stream().limit(30).toList());
    }
}
