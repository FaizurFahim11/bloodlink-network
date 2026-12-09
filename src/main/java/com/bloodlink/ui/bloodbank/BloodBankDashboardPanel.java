package com.bloodlink.ui.bloodbank;

import com.bloodlink.dao.BloodUnitDao;
import com.bloodlink.dao.DonorDao;
import com.bloodlink.dao.WorkRequestDao;
import com.bloodlink.model.BloodType;
import com.bloodlink.model.Component;
import com.bloodlink.model.UnitStatus;
import com.bloodlink.model.workqueue.RequestType;
import com.bloodlink.service.Session;
import com.bloodlink.ui.components.BarChartPanel;
import com.bloodlink.ui.components.Card;
import com.bloodlink.ui.components.DonutChartPanel;
import com.bloodlink.ui.components.StatCard;
import com.bloodlink.ui.components.StatusColors;
import com.bloodlink.ui.components.UiTheme;
import com.bloodlink.ui.components.WorkAreaPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JPanel;

/** Blood bank overview: stock levels by blood type and component, expiry risk and open orders. */
public class BloodBankDashboardPanel extends WorkAreaPanel {

    private final BloodUnitDao units = new BloodUnitDao();
    private final DonorDao donors = new DonorDao();
    private final WorkRequestDao requests = new WorkRequestDao();

    private final StatCard available = new StatCard("Units available", UiTheme.SUCCESS);
    private final StatCard quarantine = new StatCard("Awaiting screening", UiTheme.WARNING);
    private final StatCard expiring = new StatCard("Expiring within 7 days", UiTheme.DANGER);
    private final StatCard openOrders = new StatCard("Open hospital orders", UiTheme.INFO);
    private final StatCard donorCount = new StatCard("Registered donors", new Color(0x6A, 0x1B, 0x9A));
    private final BarChartPanel byType = new BarChartPanel(UiTheme.PRIMARY);
    private final BarChartPanel byComponent = new BarChartPanel(UiTheme.INFO);
    private final DonutChartPanel byStatus = new DonutChartPanel();

    public BloodBankDashboardPanel(Session session) {
        super(session, "Blood Bank Dashboard", session.getEnterpriseName() + " — inventory health and demand");
        JPanel kpis = new JPanel(new GridLayout(1, 5, 14, 0));
        kpis.setOpaque(false);
        kpis.add(available);
        kpis.add(quarantine);
        kpis.add(expiring);
        kpis.add(openOrders);
        kpis.add(donorCount);
        JPanel charts = new JPanel(new GridLayout(2, 2, 14, 14));
        charts.setOpaque(false);
        charts.add(new Card("Available units by blood type", byType));
        charts.add(new Card("Inventory by status", byStatus));
        charts.add(new Card("Available units by component", byComponent));
        charts.add(new Card("Stock guidance", guidance()));
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);
        content.add(kpis, BorderLayout.NORTH);
        content.add(charts, BorderLayout.CENTER);
        setBody(content);
    }

    private javax.swing.JComponent guidance() {
        javax.swing.JLabel l = new javax.swing.JLabel("<html><div style='width:420px'>"
                + "• <b>O-</b> is the universal red-cell donor type — keep it above 5 units for emergencies.<br><br>"
                + "• <b>AB plasma</b> is the universal plasma — reserve it for unknown-type trauma patients.<br><br>"
                + "• Platelets expire after 5 days: dispatch the oldest compatible units first (FEFO).<br><br>"
                + "• Units in quarantine cannot be crossmatched until the laboratory screens them.</div></html>");
        l.setForeground(UiTheme.TEXT);
        l.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        return l;
    }

    @Override
    protected void reload() {
        int ent = session.getEnterpriseId();
        Map<String, Integer> rawType = units.countAvailableByBloodType(ent);
        Map<String, Integer> type = new LinkedHashMap<>();
        int total = 0;
        for (BloodType t : BloodType.values()) {
            int v = rawType.getOrDefault(t.name(), 0);
            type.put(t.getLabel(), v);
            total += v;
        }
        byType.setData(type);
        available.setValue(total);

        Map<String, Integer> rawComp = units.countAvailableByComponent(ent);
        Map<String, Integer> comp = new LinkedHashMap<>();
        for (Component c : Component.values()) {
            comp.put(c.getDisplayName(), rawComp.getOrDefault(c.name(), 0));
        }
        byComponent.setData(comp);

        Map<String, Integer> rawStatus = units.countByStatus(ent);
        Map<String, Integer> status = new LinkedHashMap<>();
        Map<String, Color> colors = new LinkedHashMap<>();
        for (UnitStatus s : UnitStatus.values()) {
            int v = rawStatus.getOrDefault(s.name(), 0);
            if (v > 0) {
                String label = s == UnitStatus.QUARANTINE ? "Quarantine" : s == UnitStatus.RESERVED ? "Reserved"
                        : s == UnitStatus.DELIVERED ? "Delivered" : s.toString();
                status.put(label, v);
                colors.put(label, StatusColors.colorFor(s));
            }
        }
        byStatus.setData(status, colors);
        quarantine.setValue(rawStatus.getOrDefault(UnitStatus.QUARANTINE.name(), 0));
        expiring.setValue(units.countExpiringWithin(ent, 7));
        openOrders.setValue(requests.countOpenToOrg(session.getOrganizationId(), RequestType.BLOOD_SUPPLY_REQUEST));
        donorCount.setValue(donors.countByEnterprise(ent));
    }
}
