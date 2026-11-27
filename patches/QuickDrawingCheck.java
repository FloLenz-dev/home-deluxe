import java.awt.EventQueue;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.Locale;

import javax.swing.JComponent;
import javax.swing.undo.UndoManager;
import javax.swing.undo.UndoableEditSupport;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.PlanController;

/**
 * Checks the Home Deluxe quick drawing features by driving PlanController
 * like the plan component does.
 */
public class QuickDrawingCheck {
  private static int failures = 0;

  public static void main(String [] args) throws Exception {
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          try {
            runChecks();
          } catch (Throwable ex) {
            ex.printStackTrace();
            failures++;
          }
        }
      });
    System.out.println(failures == 0 ? "ALL CHECKS PASSED" : failures + " CHECK(S) FAILED");
    System.exit(failures == 0 ? 0 : 1);
  }

  private static void check(boolean condition, String message) {
    System.out.println((condition ? "  ok   " : "  FAIL ") + message);
    if (!condition) {
      failures++;
    }
  }

  private static boolean near(float a, float b) {
    return Math.abs(a - b) < 0.01f;
  }

  private static void type(JComponent component, String text) {
    for (char c : text.toCharArray()) {
      KeyEvent ev = new KeyEvent(component, KeyEvent.KEY_TYPED, System.currentTimeMillis(), 0, KeyEvent.VK_UNDEFINED, c);
      for (KeyListener listener : component.getKeyListeners()) {
        listener.keyTyped(ev);
      }
    }
  }

  private static JComponent findPlanComponent(java.awt.Container container) {
    if (container instanceof com.eteks.sweethome3d.swing.PlanComponent) {
      return (JComponent)container;
    }
    for (java.awt.Component child : container.getComponents()) {
      if (child instanceof java.awt.Container) {
        JComponent found = findPlanComponent((java.awt.Container)child);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static void runChecks() {
    Locale.setDefault(Locale.GERMANY);
    Home home = new Home();
    UserPreferences preferences = new DefaultUserPreferences();
    preferences.setMagnetismEnabled(false);
    UndoableEditSupport undoSupport = new UndoableEditSupport();
    UndoManager undoManager = new UndoManager();
    undoSupport.addUndoableEditListener(undoManager);
    PlanController controller = new PlanController(home, preferences, new SwingViewFactory(), null, undoSupport);
    JComponent planComponent = findPlanComponent((java.awt.Container)controller.getView());
    System.out.println("Plan view: " + controller.getView().getClass().getSimpleName() + ", key target: " + planComponent.getClass().getSimpleName());
    float thickness = preferences.getNewWallThickness();
    System.out.println("Unit: " + preferences.getLengthUnit() + ", new wall thickness: " + thickness);

    // A. Walls typed with the keyboard, direction given by the mouse
    System.out.println("A. Wall direct entry");
    controller.setMode(PlanController.Mode.WALL_CREATION);
    controller.moveMouse(0, 0);
    controller.pressMouse(0, 0, 1, false, false);
    controller.releaseMouse(0, 0);
    float [][] moves = {{100, 0}, {420, 100}, {300, 510}, {0, 300}};
    String [] lengths = {"420", "510", "420", "510"};
    for (int i = 0; i < moves.length; i++) {
      controller.moveMouse(moves [i][0], moves [i][1]);
      type(planComponent, lengths [i]);
      controller.setEditionActivated(false); // Enter
    }
    check(home.getWalls().size() == 4, "4 walls created (got " + home.getWalls().size() + ")");
    Wall [] walls = home.getWalls().toArray(new Wall [0]);
    float [][] expected = {{0, 0, 420, 0}, {420, 0, 420, 510}, {420, 510, 0, 510}, {0, 510, 0, 0}};
    for (int i = 0; i < Math.min(4, walls.length); i++) {
      Wall w = walls [i];
      check(near(w.getXStart(), expected [i][0]) && near(w.getYStart(), expected [i][1])
          && near(w.getXEnd(), expected [i][2]) && near(w.getYEnd(), expected [i][3]),
          "wall " + (i + 1) + " = (" + w.getXStart() + "," + w.getYStart() + ")-(" + w.getXEnd() + "," + w.getYEnd() + ")");
    }
    if (walls.length == 4) {
      check(walls [3].getWallAtEnd() == walls [0] && walls [0].getWallAtStart() == walls [3],
          "loop closed automatically: last wall joined to first wall");
    }
    check(controller.getMode() == PlanController.Mode.WALL_CREATION, "still in wall mode after closing");

    // A2. Escape during direct entry cancels only the typed value
    controller.moveMouse(800, 0);
    controller.pressMouse(800, 0, 1, false, false);
    controller.releaseMouse(800, 0);
    controller.moveMouse(900, 0);
    type(planComponent, "250");
    controller.escape();
    check(home.getWalls().size() == 5, "Esc during typing keeps the wall being drawn (walls=" + home.getWalls().size() + ")");
    controller.escape();
    check(home.getWalls().size() == 4, "second Esc ends drawing without a new wall (walls=" + home.getWalls().size() + ")");

    // B. Rectangle room dragged with the mouse
    System.out.println("B. Rectangle room by drag");
    controller.setMode(PlanController.Mode.ROOM_CREATION);
    controller.moveMouse(1000, 0);
    controller.pressMouse(1000, 0, 1, false, false);
    controller.moveMouse(1200, 100);
    controller.moveMouse(1350, 400);
    controller.releaseMouse(1350, 400);
    check(home.getRooms().size() == 1, "1 room created (got " + home.getRooms().size() + ")");
    if (home.getRooms().size() == 1) {
      Room room = home.getRooms().get(0);
      check(room.getPointCount() == 4, "room has 4 points");
      check(near(room.getArea(), 350 * 400), "room area = 350 x 400 cm (got " + room.getArea() + ")");
    }
    check(home.getWalls().size() == 8, "4 walls built around the room (walls=" + home.getWalls().size() + ")");
    if (home.getWalls().size() == 8) {
      Wall top = home.getWalls().toArray(new Wall [0]) [4];
      float [][] p = top.getPoints();
      float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
      for (float [] point : p) { minY = Math.min(minY, point [1]); maxY = Math.max(maxY, point [1]); }
      check(near(maxY, 0) || near(minY, 400), "wall inner side lies on the room border (y range " + minY + ".." + maxY + ")");
    }
    check(controller.getMode() == PlanController.Mode.ROOM_CREATION, "still in room mode");

    // C. Rectangle room typed with the keyboard, next to the first one
    System.out.println("C. Rectangle room by keyboard");
    float x0 = 1350 + thickness;
    controller.moveMouse(x0, 0);
    controller.pressMouse(x0, 0, 1, false, false);
    controller.releaseMouse(x0, 0);
    controller.moveMouse(x0 + 50, 50);
    type(planComponent, "300");
    controller.updateEditableProperty(PlanController.EditableProperty.DEPTH, 250f); // value typed after Tab
    controller.setEditionActivated(false); // Enter
    check(home.getRooms().size() == 2, "2nd room created (got " + home.getRooms().size() + ")");
    if (home.getRooms().size() == 2) {
      Room room = home.getRooms().get(1);
      float [][] pts = room.getPoints();
      check(near(pts [0][0], x0) && near(pts [2][0], x0 + 300) && near(pts [2][1], 250),
          "room 2 = " + pts [0][0] + "," + pts [0][1] + " -> " + pts [2][0] + "," + pts [2][1]);
    }
    int wallsAfterC = home.getWalls().size();
    check(wallsAfterC > 8 && wallsAfterC <= 12, "walls added around room 2 without duplicating the shared wall (walls=" + wallsAfterC + ")");

    // D. One undo removes room 2 and its walls together
    System.out.println("D. Undo");
    undoManager.undo();
    check(home.getRooms().size() == 1 && home.getWalls().size() == 8,
        "one undo removed room 2 and its walls (rooms=" + home.getRooms().size() + ", walls=" + home.getWalls().size() + ")");

    // E. Classic polygon room drawing by clicks still works
    System.out.println("E. Classic room clicks");
    controller.moveMouse(3000, 0);
    controller.pressMouse(3000, 0, 1, false, false);
    controller.releaseMouse(3000, 0);
    controller.moveMouse(3200, 0);
    controller.pressMouse(3200, 0, 1, false, false);
    controller.releaseMouse(3200, 0);
    controller.moveMouse(3100, 200);
    controller.pressMouse(3100, 200, 1, false, false);
    controller.releaseMouse(3100, 200);
    controller.pressMouse(3100, 200, 2, false, false);
    controller.releaseMouse(3100, 200);
    check(home.getRooms().size() == 2 && home.getRooms().get(1).getPointCount() == 3,
        "triangle room created by clicks");
    check(home.getWalls().size() == 8, "no walls added for classic room");
  }
}
