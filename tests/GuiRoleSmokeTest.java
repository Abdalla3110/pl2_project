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
                    check(findButton(dashboard[0].getContentPane(),"Update Selected")==null,"Doctor sees Update button");
                    check(findButton(dashboard[0].getContentPane(),"Cancel Selected")==null,"Doctor sees Cancel button");
                    check(findButton(dashboard[0].getContentPane(),"Delete Selected")==null,"Doctor sees Delete button");
                    check(findButton(dashboard[0].getContentPane(),"Generate")!=null,"Doctor report Generate button missing");
                    check(findButton(dashboard[0].getContentPane(),"Mark Completed")!=null,"Doctor Mark Completed missing");
                    check(findButton(dashboard[0].getContentPane(),"Mark No-show")!=null,"Doctor Mark No-show missing");
                }
                if(account[1].equals("PATIENT")) {
                    check(names.contains("Medical Records") && !names.contains("Reports") && !names.contains("Administration (Users & Departments)") && !names.contains("My Availability"),"Patient tabs incorrect");
                    JComboBox<?> doctorCombo = findByName(dashboard[0].getContentPane(), "apptDoctorCombo");
                    check(doctorCombo != null, "Patient doctor combo missing");
                    check(doctorCombo.isEnabled(), "Patient doctor combo must be enabled");
                    check(doctorCombo.getItemCount() > 0, "Patient doctor combo is empty");
                    JComboBox<?> statusCombo = findByName(dashboard[0].getContentPane(), "apptStatusCombo");
                    check(statusCombo != null && statusCombo.getItemCount() == 2, "Patient status combo must offer exactly SCHEDULED and CANCELED");
                }
                logout[0]=findButton(dashboard[0].getContentPane(),"Logout");
                check(logout[0]!=null,"Logout button missing"); logout[0].doClick();
            });
            Thread.sleep(150);
        }
        SwingUtilities.invokeAndWait(() -> { for(Window w:Window.getWindows()) w.dispose(); });
        System.out.println("PASS: Actual Swing login/logout event flow and role-specific dashboards for Admin, Doctor, Patient.");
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
