import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionListener;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.PlanComponent;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.PlanController;

/**
 * Renders a small plan into PNG files to check the plan display visually:
 * <code>none.png</code> (plain), <code>hover.png</code> (mouse over the top wall)
 * and <code>all.png</code> (all wall lengths visible).
 * Usage: <code>java -cp app\SweetHome3D-HomeDeluxe.jar;classes RenderPlanCheck outputDir</code>
 */
public class RenderPlanCheck {
  public static void main(final String [] args) throws Exception {
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    final String outputDir = args.length > 0 ? args [0] : ".";
    final UserPreferences preferences = new DefaultUserPreferences();
    final Home home = new Home();
    home.addWall(new Wall(0, 0, 400, 0, 20, 250));
    home.addWall(new Wall(400, 0, 400, 300, 20, 250));
    home.addWall(new Wall(400, 300, 0, 300, 20, 250));
    home.addWall(new Wall(0, 300, 0, 0, 20, 250));
    Wall roundWall = new Wall(0, 300, 400, 300, 20, 250);
    roundWall.setArcExtent((float)(Math.PI / 2));
    home.addWall(roundWall);
    SwingUtilities.invokeAndWait(new Runnable() {
        public void run() {
          try {
            PlanController controller = new PlanController(home, preferences, new SwingViewFactory(), null, null);
            PlanComponent plan = new PlanComponent(home, preferences, controller);
            plan.setSize(plan.getPreferredSize());
            render(plan, new File(outputDir, "none.png"));
            // Simulate mouse over the middle of the top wall
            float scale = plan.getScale();
            MouseEvent ev = new MouseEvent(plan, MouseEvent.MOUSE_MOVED, 0, 0,
                (int)((200 - plan.convertXPixelToModel(0)) * scale),
                (int)((0 - plan.convertYPixelToModel(0)) * scale), 0, false);
            for (MouseMotionListener listener : plan.getMouseMotionListeners()) {
              listener.mouseMoved(ev);
            }
            render(plan, new File(outputDir, "hover.png"));
            plan.setWallLengthsVisible(true);
            render(plan, new File(outputDir, "all.png"));
          } catch (Exception ex) {
            ex.printStackTrace();
          }
        }
      });
    System.exit(0);
  }

  private static void render(PlanComponent plan, File file) throws Exception {
    BufferedImage image = new BufferedImage(plan.getWidth(), plan.getHeight(), BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = image.createGraphics();
    plan.paint(g2D);
    g2D.dispose();
    ImageIO.write(image, "png", file);
    System.out.println("wrote " + file);
  }
}
