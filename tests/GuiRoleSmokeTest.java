import gui.LoginFrame;
import gui.MainDashboardFrame;
import service.HospitalService;
import javax.swing.*;
import java.awt.*;
import java.util.*;

/** Drives the real Swing login form and verifies the dashboard shown for each role. */
public class GuiRoleSmokeTest {
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }

    public static void main(String[] args) throws Exception {
        HospitalService service = new HospitalService();
        String[][] accounts = {{"admin","ADMIN"},{"dr.ali","DOCTOR"},{"pat1","PATIENT"}};
        for (String[] account : accounts) {
            final LoginFrame[] login = new LoginFrame[1];
            SwingUtilities.invokeAndWait(() -> { login[0]=new LoginFrame(service); login[0].setVisible(true); });
            final JTextField[] username = new JTextField[1];
            final JPasswordField[] password = new JPasswordField[1];
            final JButton[] loginButton = new JButton[1];
            SwingUtilities.invokeAndWait(() -> {
                username[0]=find(login[0].getContentPane(),JTextField.class);
                password[0]=find(login[0].getContentPane(),JPasswordField.class);
                loginButton[0]=findButton(login[0].getContentPane(),"Login");
                check(username[0]!=null && password[0]!=null && loginButton[0]!=null,"Login controls missing");
                username[0].setText(account[0]); password[0].setText("1234");
                loginButton[0].doClick();
            });
            final MainDashboardFrame[] dashboard = new MainDashboardFrame[1];
            for(int attempt=0;attempt<20 && dashboard[0]==null;attempt++) {
                Thread.sleep(100);
                for(Window w:Window.getWindows()) if(w instanceof MainDashboardFrame && w.isVisible()) dashboard[0]=(MainDashboardFrame)w;
            }
            check(dashboard[0]!=null,"GUI login did not open dashboard for "+account[0]);
            final JButton[] logout = new JButton[1];
            SwingUtilities.invokeAndWait(() -> {
                JTabbedPane tabs=find(dashboard[0].getContentPane(),JTabbedPane.class);
                check(tabs!=null,"No dashboard tabs for "+account[0]);
                Set<String> names=new HashSet<>(); for(int i=0;i<tabs.getTabCount();i++) names.add(tabs.getTitleAt(i));
                check(names.contains("Appointments") && names.contains("My Profile"),"Missing common tabs for "+account[0]);
                if(account[1].equals("ADMIN")) {
                    check(names.contains("Administration (Users & Departments)") && names.contains("Reports") && names.contains("Medical Records"),"Admin tabs incorrect");
                    check(!names.contains("My Availability"),"Admin must not see My Availability");
                }
                if(account[1].equals("DOCTOR")) {
                    check(names.contains("Medical Records") && names.contains("My Availability") && !names.contains("Reports") && !names.contains("Administration (Users & Departments)"),"Doctor tabs incorrect");
                    check(findButton(dashboard[0].getContentPane(),"Book New Appointment")==null,"Doctor sees Book button");
                    Component apptTab = null;
                    for(int i=0;i<tabs.getTabCount();i++) if(tabs.getTitleAt(i).equals("Appointments")) { tabs.setSelectedIndex(i); apptTab=tabs.getSelectedComponent(); }
                    check(apptTab!=null,"Doctor Appointments tab missing");
                    check(findButton((Container)apptTab,"Update Selected")==null,"Doctor sees appointment Update button");
                    check(findButton(dashboard[0].getContentPane(),"Cancel Selected")==null,"Doctor sees Cancel button");
                    check(findButton(dashboard[0].getContentPane(),"Delete Selected")==null,"Doctor sees Delete button");
                    check(findButton(dashboard[0].getContentPane(),"Generate")!=null,"Doctor report Generate button missing");
                    check(findButton(dashboard[0].getContentPane(),"Mark Completed")!=null,"Doctor Mark Completed missing");
                    check(findButton(dashboard[0].getContentPane(),"Mark No-show")!=null,"Doctor Mark No-show missing");
                    // C3/C4: doctor's records panel has form + exactly 3 buttons.
                    for(int i=0;i<tabs.getTabCount();i++) if(tabs.getTitleAt(i).equals("Medical Records")) tabs.setSelectedIndex(i);
                    tabs.getSelectedComponent().validate();
                    check(countComponents((Container)tabs.getSelectedComponent(),JButton.class)==3,"Doctor records panel must have 3 buttons");
                    check(countComponents((Container)tabs.getSelectedComponent(),gui.DateField.class)==1,"Doctor records panel must have 1 DateField");
                    // C7: doctor dashboard has 4 DateFields total (report 2, availability 1, records 1), no typed dates.
                    check(countComponents(dashboard[0].getContentPane(),gui.DateField.class)==4,"Doctor must have 4 DateFields");
                    // C5: availability panel has Update Selected button.
                    for(int i=0;i<tabs.getTabCount();i++) if(tabs.getTitleAt(i).equals("My Availability")) tabs.setSelectedIndex(i);
                    check(findButton((Container)tabs.getSelectedComponent(),"Update Selected")!=null,"Availability Update Selected missing");
                }
                if(account[1].equals("PATIENT")) {
                    check(names.contains("Medical Records") && !names.contains("Reports") && !names.contains("Administration (Users & Departments)") && !names.contains("My Availability"),"Patient tabs incorrect");
                    JComboBox<?> doctorCombo = findByName(dashboard[0].getContentPane(), "apptDoctorCombo");
                    check(doctorCombo != null, "Patient doctor combo missing");
                    check(doctorCombo.isEnabled(), "Patient doctor combo must be enabled");
                    check(doctorCombo.getItemCount() > 0, "Patient doctor combo is empty");
                    JComboBox<?> statusCombo = findByName(dashboard[0].getContentPane(), "apptStatusCombo");
                    check(statusCombo != null && statusCombo.getItemCount() == 2, "Patient status combo must offer exactly SCHEDULED and CANCELED");
                    // A1: no duplicate block labels in the time combo.
                    JComboBox<?> timeCombo = findByName(dashboard[0].getContentPane(), "apptTimeCombo");
                    check(timeCombo != null, "Patient time combo missing");
                    Set<String> seenTimes = new HashSet<>();
                    for(int i=0;i<timeCombo.getItemCount();i++) check(seenTimes.add(timeCombo.getItemAt(i).toString()),"Duplicate time block in picker: "+timeCombo.getItemAt(i));
                    // Booking path must exist.
                    check(findButton(dashboard[0].getContentPane(),"Book New Appointment")!=null,"Patient Book button missing");
                    // C3: patient's records tab is a plain table, no buttons.
                    for(int i=0;i<tabs.getTabCount();i++) if(tabs.getTitleAt(i).equals("Medical Records")) tabs.setSelectedIndex(i);
                    check(countComponents((Container)tabs.getSelectedComponent(),JTable.class)==1,"Patient records tab must have exactly one JTable");
                    check(countComponents((Container)tabs.getSelectedComponent(),JButton.class)==0,"Patient records tab must have no buttons");
                    // C7: patient has exactly 1 DateField (appointment date).
                    check(countComponents(dashboard[0].getContentPane(),gui.DateField.class)==1,"Patient must have 1 DateField");
                }
                if(account[1].equals("ADMIN")) {
                    // C3: admin's records tab is a plain table listing all records, no buttons.
                    for(int i=0;i<tabs.getTabCount();i++) if(tabs.getTitleAt(i).equals("Medical Records")) tabs.setSelectedIndex(i);
                    check(countComponents((Container)tabs.getSelectedComponent(),JTable.class)==1,"Admin records tab must have exactly one JTable");
                    check(countComponents((Container)tabs.getSelectedComponent(),JButton.class)==0,"Admin records tab must have no buttons");
                    // C7: admin has 4 DateFields (appt filter 2, reports 2).
                    check(countComponents(dashboard[0].getContentPane(),gui.DateField.class)==4,"Admin must have 4 DateFields");
                }
                logout[0]=findButton(dashboard[0].getContentPane(),"Logout");
                check(logout[0]!=null,"Logout button missing"); logout[0].doClick();
            });
            Thread.sleep(150);
        }
        SwingUtilities.invokeAndWait(() -> { for(Window w:Window.getWindows()) w.dispose(); });
        System.out.println("PASS: Actual Swing login/logout event flow and role-specific dashboards for Admin, Doctor, Patient.");
    }
    private static int countComponents(Container c,Class<?> type) {
        int n=0;
        for(Component x:c.getComponents()) {
            if(type.isInstance(x)
                    && !(x instanceof JButton && x.getClass().getSimpleName().contains("ScrollButton"))
                    && !(x.getParent() instanceof gui.DateField)
                    && !(x.getParent() instanceof JComboBox)) n++;
            if(x instanceof Container) n+=countComponents((Container)x,type);
        }
        return n;
    }
    private static <T extends Component> T find(Container c,Class<T> type) {
        for(Component x:c.getComponents()) { if(type.isInstance(x)) return type.cast(x); if(x instanceof Container){T v=find((Container)x,type);if(v!=null)return v;} } return null;
    }
    private static JButton findButton(Container c,String label) {
        for(Component x:c.getComponents()) { if(x instanceof JButton && label.equals(((JButton)x).getText())) return (JButton)x; if(x instanceof Container){JButton b=findButton((Container)x,label);if(b!=null)return b;} } return null;
    }
    private static JComboBox<?> findByName(Container c,String name) {
        for(Component x:c.getComponents()) { if(x instanceof JComboBox && name.equals(x.getName())) return (JComboBox<?>)x; if(x instanceof Container){JComboBox<?> b=findByName((Container)x,name);if(b!=null)return b;} } return null;
    }
}
