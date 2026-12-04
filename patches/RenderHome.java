import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.io.HomeFileRecorder;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.PlanComponent;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.PlanController;

/** Usage: RenderHome file.sh3d out.png [scale] [lengths] */
public class RenderHome {
  public static void main(final String [] args) throws Exception {
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    final UserPreferences preferences = new DefaultUserPreferences();
    final Home home = new HomeFileRecorder().readHome(args [0]);
    final float scale = args.length > 2 ? Float.parseFloat(args [2]) : 1.5f;
    final boolean lengths = args.length > 3;
    SwingUtilities.invokeAndWait(new Runnable() {
        public void run() {
          try {
            PlanController controller = new PlanController(home, preferences, new SwingViewFactory(), null, null);
            PlanComponent plan = new PlanComponent(home, preferences, controller);
            plan.setScale(scale);
            plan.setWallLengthsVisible(lengths);
            plan.setSize(plan.getPreferredSize());
            BufferedImage image = new BufferedImage(plan.getWidth(), plan.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g2D = image.createGraphics();
            plan.paint(g2D);
            g2D.dispose();
            ImageIO.write(image, "png", new File(args [1]));
            System.out.println("wrote " + args [1]);
          } catch (Exception ex) {
            ex.printStackTrace();
          }
        }
      });
    System.exit(0);
  }
}
