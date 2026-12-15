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
        String[][] accounts = {{"admin","ADMIN"},{"emp","EMPLOYEE"},{"dr.ali","DOCTOR"},{"pat1","PATIENT"}};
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
                if(account[1].equals("ADMIN")) check(names.contains("Administration (Users & Departments)") && names.contains("Reports") && names.contains("Medical Records"),"Admin tabs incorrect");
                if(account[1].equals("EMPLOYEE")) check(!names.contains("Reports") && !names.contains("Administration (Users & Departments)"),"Employee has admin tabs");
                if(account[1].equals("DOCTOR")) check(names.contains("Medical Records") && !names.contains("Reports"),"Doctor tabs incorrect");
                if(account[1].equals("PATIENT")) check(names.contains("Medical Records") && !names.contains("Reports") && !names.contains("Administration (Users & Departments)"),"Patient tabs incorrect");
                logout[0]=findButton(dashboard[0].getContentPane(),"Logout");
                check(logout[0]!=null,"Logout button missing"); logout[0].doClick();
            });
            Thread.sleep(150);
        }
        SwingUtilities.invokeAndWait(() -> { for(Window w:Window.getWindows()) w.dispose(); });
        System.out.println("PASS: Actual Swing login/logout event flow and role-specific dashboards for Admin, Employee, Doctor, Patient.");
    }
    private static <T extends Component> T find(Container c,Class<T> type) {
        for(Component x:c.getComponents()) { if(type.isInstance(x)) return type.cast(x); if(x instanceof Container){T v=find((Container)x,type);if(v!=null)return v;} } return null;
    }
    private static JButton findButton(Container c,String label) {
        for(Component x:c.getComponents()) { if(x instanceof JButton && label.equals(((JButton)x).getText())) return (JButton)x; if(x instanceof Container){JButton b=findButton((Container)x,label);if(b!=null)return b;} } return null;
    }
}
