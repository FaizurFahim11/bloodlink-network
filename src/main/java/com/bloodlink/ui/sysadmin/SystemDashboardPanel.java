package com.bloodlink.ui.sysadmin;

import com.bloodlink.dao.BloodUnitDao;
import com.bloodlink.dao.EnterpriseDao;
import com.bloodlink.dao.NetworkDao;
import com.bloodlink.dao.UserAccountDao;
import com.bloodlink.dao.WorkRequestDao;
import com.bloodlink.model.workqueue.RequestStatus;
import com.bloodlink.model.workqueue.RequestType;
import com.bloodlink.model.workqueue.WorkRequest;
import com.bloodlink.role.RoleType;
import com.bloodlink.service.Session;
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

/** Ecosystem-wide overview: KPIs, charts and the latest work requests across all enterprises. */
public class SystemDashboardPanel extends WorkAreaPanel {

    private final NetworkDao networks = new NetworkDao();
    private final EnterpriseDao enterprises = new EnterpriseDao();
    private final UserAccountDao users = new UserAccountDao();
    private final WorkRequestDao requests = new WorkRequestDao();
    private final BloodUnitDao units = new BloodUnitDao();

    private final StatCard netCard = new StatCard("Networks", UiTheme.INFO);
    private final StatCard entCard = new StatCard("Enterprises", UiTheme.PRIMARY);
    private final StatCard userCard = new StatCard("User accounts", UiTheme.SUCCESS);
    private final StatCard openCard = new StatCard("Open work requests", UiTheme.WARNING);
    private final StatCard unitCard = new StatCard("Units available (all banks)", new Color(0x6A, 0x1B, 0x9A));
    private final DonutChartPanel statusChart = new DonutChartPanel();
    private final BarChartPanel typeChart = new BarChartPanel(UiTheme.INFO);
    private final BarChartPanel roleChart = new BarChartPanel(UiTheme.SUCCESS);
    private final ListTableModel<WorkRequest> model = new ListTableModel<>();

    public SystemDashboardPanel(Session session) {
        super(session, "Ecosystem Dashboard", "Live view of every network, enterprise and work request");
        JPanel kpis = new JPanel(new GridLayout(1, 5, 14, 0));
        kpis.setOpaque(false);
        kpis.add(netCard);
        kpis.add(entCard);
        kpis.add(userCard);
        kpis.add(openCard);
        kpis.add(unitCard);

        JPanel charts = new JPanel(new GridLayout(1, 3, 14, 0));
        charts.setOpaque(false);
        charts.add(new Card("Work requests by status", statusChart));
        charts.add(new Card("Work requests by type", typeChart));
        charts.add(new Card("Accounts by role", roleChart));
        charts.setPreferredSize(new Dimension(0, 280));

        model.column("#", WorkRequest::getId).column("Type", WorkRequest::getType)
                .column("From", WorkRequest::getFromEnterpriseName).column("To", WorkRequest::getToEnterpriseName)
                .column("Request", WorkRequest::getSummary).column("Status", WorkRequest::getStatus)
                .column("Updated", r -> Fmt.dateTime(r.getUpdatedAt()));
        DataTable<WorkRequest> table = new DataTable<>(model);

        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        top.add(kpis, BorderLayout.NORTH);
        top.add(charts, BorderLayout.CENTER);
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);
        content.add(top, BorderLayout.NORTH);
        content.add(new Card("Recent work requests (all enterprises)", table.inScrollPane()), BorderLayout.CENTER);
        setBody(content);
    }

    @Override
    protected void reload() {
        netCard.setValue(networks.count());
        entCard.setValue(enterprises.count());
        userCard.setValue(users.count());
        openCard.setValue(requests.countOpen());
        unitCard.setValue(units.countTotalAvailable());

        Map<String, Integer> byStatus = new LinkedHashMap<>();
        Map<String, Color> colors = new LinkedHashMap<>();
        requests.countByStatus(null).forEach((k, v) -> {
            RequestStatus s = RequestStatus.valueOf(k);
            byStatus.put(s.toString(), v);
            colors.put(s.toString(), StatusColors.colorFor(s));
        });
        statusChart.setData(byStatus, colors);

        Map<String, Integer> byType = new LinkedHashMap<>();
        Map<String, Integer> raw = requests.countByType();
        for (RequestType t : RequestType.values()) {
            byType.put(shortName(t), raw.getOrDefault(t.name(), 0));
        }
        typeChart.setData(byType);

        Map<String, Integer> byRole = new LinkedHashMap<>();
        Map<String, Integer> rawRoles = users.countGroupedByRole();
        for (RoleType r : RoleType.values()) {
            byRole.put(shortRole(r), rawRoles.getOrDefault(r.name(), 0));
        }
        roleChart.setData(byRole);
        model.setRows(requests.findAll().stream().limit(50).toList());
    }

    private static String shortName(RequestType t) {
        return switch (t) {
            case PATIENT_BLOOD_REQUEST -> "Patient";
            case BLOOD_SUPPLY_REQUEST -> "Supply";
            case CROSSMATCH_TEST_REQUEST -> "Crossmatch";
            case BLOOD_DELIVERY_REQUEST -> "Delivery";
        };
    }

    private static String shortRole(RoleType r) {
        return switch (r) {
            case SYSTEM_ADMIN -> "Sys Admin";
            case HOSPITAL_ADMIN -> "Hosp Admin";
            case DOCTOR -> "Doctor";
            case BLOOD_BANK_ADMIN -> "BB Admin";
            case LAB_TECHNICIAN -> "Lab Tech";
        };
    }
}
