import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import javax.swing.undo.UndoManager;
import javax.swing.undo.UndoableEditSupport;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.io.HomeFileRecorder;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.PlanComponent;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.PlanController;

/**
 * Loads a home, drags the rooms containing the given points by dx and renders before / after / undo.
 * Usage: RoomMoveCheck home.sh3d outDir dx x1 y1 [x2 y2 ...]
 */
public class RoomMoveCheck {
  public static void main(final String [] args) throws Exception {
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    final Home home = new HomeFileRecorder().readHome(args [0]);
    final File out = new File(args [1]);
    final float dx = Float.parseFloat(args [2]);
    SwingUtilities.invokeAndWait(new Runnable() {
        public void run() {
          try {
            UserPreferences preferences = new DefaultUserPreferences();
            preferences.setMagnetismEnabled(false);
            UndoableEditSupport undoSupport = new UndoableEditSupport();
            UndoManager undoManager = new UndoManager();
            undoSupport.addUndoableEditListener(undoManager);
            PlanController controller = new PlanController(home, preferences, new SwingViewFactory(), null, undoSupport);
            PlanComponent plan = new PlanComponent(home, preferences, controller);
            plan.setSize(plan.getPreferredSize());
            String before = dump(home);
            render(plan, new File(out, "before.png"));
            List<Selectable> rooms = new ArrayList<Selectable>();
            for (int i = 3; i + 1 < args.length; i += 2) {
              float x = Float.parseFloat(args [i]);
              float y = Float.parseFloat(args [i + 1]);
              Room smallest = null;
              for (Room room : home.getRooms()) {
                if (room.containsPoint(x, y, 0) && (smallest == null || room.getArea() < smallest.getArea())) {
                  smallest = room;
                }
              }
              rooms.add(smallest);
            }
            home.setSelectedItems(rooms);
            float x = Float.parseFloat(args [3]);
            float y = Float.parseFloat(args [4]);
            controller.setMode(PlanController.Mode.SELECTION);
            controller.moveMouse(x, y);
            controller.pressMouse(x, y, 1, false, false);
            controller.moveMouse(x + dx / 2, y);
            controller.moveMouse(x + dx, y);
            controller.releaseMouse(x + dx, y);
            System.out.println("selected after move: " + home.getSelectedItems().size() + ", walls: " + home.getWalls().size());
            render(plan, new File(out, "after.png"));
            undoManager.undo();
            render(plan, new File(out, "undo.png"));
            System.out.println(before.equals(dump(home)) ? "UNDO RESTORES ORIGINAL" : "UNDO DIFFERS\n" + before + "\n---\n" + dump(home));
          } catch (Exception ex) {
            ex.printStackTrace();
          }
        }
      });
    System.exit(0);
  }

  private static String dump(Home home) {
    StringBuilder sb = new StringBuilder();
    for (Wall w : home.getWalls()) {
      sb.append(String.format("%.2f,%.2f-%.2f,%.2f s=%s e=%s%n", w.getXStart(), w.getYStart(), w.getXEnd(), w.getYEnd(),
          w.getWallAtStart() != null ? w.getWallAtStart().getId() : "-", w.getWallAtEnd() != null ? w.getWallAtEnd().getId() : "-"));
    }
    for (Room r : home.getRooms()) {
      sb.append(String.format("room %.2f,%.2f area %.0f%n", r.getXCenter(), r.getYCenter(), r.getArea()));
    }
    return sb.toString();
  }

  private static void render(PlanComponent plan, File file) throws Exception {
    plan.setSize(plan.getPreferredSize());
    BufferedImage image = new BufferedImage(plan.getWidth(), plan.getHeight(), BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = image.createGraphics();
    plan.paint(g2D);
    g2D.dispose();
    ImageIO.write(image, "png", file);
  }
}
