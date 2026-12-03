import java.awt.EventQueue;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.undo.UndoManager;
import javax.swing.undo.UndoableEditSupport;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.PlanComponent;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.PlanController;

/**
 * Checks door and window placement: creation mode, direct entry, flips and templates.
 * With an output directory argument, also paints the plan into PNG files.
 */
public class OpeningsCheck {
  private static int failures = 0;

  public static void main(final String [] args) throws Exception {
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          try {
            runChecks(args.length > 0 ? args [0] : null);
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

  private static boolean near(double a, double b) {
    return Math.abs(a - b) < 0.05;
  }

  private static void type(JComponent component, String text) {
    for (char c : text.toCharArray()) {
      KeyEvent ev = new KeyEvent(component, KeyEvent.KEY_TYPED, System.currentTimeMillis(), 0, KeyEvent.VK_UNDEFINED, c);
      for (KeyListener listener : component.getKeyListeners()) {
        listener.keyTyped(ev);
      }
    }
  }

  private static PlanComponent findPlanComponent(java.awt.Container container) {
    if (container instanceof PlanComponent) {
      return (PlanComponent)container;
    }
    for (java.awt.Component child : container.getComponents()) {
      if (child instanceof java.awt.Container) {
        PlanComponent found = findPlanComponent((java.awt.Container)child);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  /**
   * Returns the minimum and maximum x or y of the piece points.
   */
  private static double [] range(HomePieceOfFurniture piece, int coordinate) {
    double min = Double.MAX_VALUE;
    double max = -Double.MAX_VALUE;
    for (float [] point : piece.getPoints()) {
      min = Math.min(min, point [coordinate]);
      max = Math.max(max, point [coordinate]);
    }
    return new double [] {min, max};
  }

  private static HomePieceOfFurniture lastPiece(Home home) {
    List<HomePieceOfFurniture> furniture = home.getFurniture();
    return furniture.get(furniture.size() - 1);
  }

  private static void runChecks(String outputDir) throws Exception {
    Locale.setDefault(Locale.GERMANY);
    Home home = new Home();
    UserPreferences preferences = new DefaultUserPreferences();
    preferences.setMagnetismEnabled(false);
    UndoableEditSupport undoSupport = new UndoableEditSupport();
    UndoManager undoManager = new UndoManager();
    undoSupport.addUndoableEditListener(undoManager);
    PlanController controller = new PlanController(home, preferences, new SwingViewFactory(), null, undoSupport);
    PlanComponent planComponent = findPlanComponent((java.awt.Container)controller.getView());

    // Room 400 x 300 with 24 cm thick walls: inner corners at (12, 12) and (388, 288)
    Wall [] walls = {new Wall(0, 0, 400, 0, 24, 250), new Wall(400, 0, 400, 300, 24, 250),
                     new Wall(400, 300, 0, 300, 24, 250), new Wall(0, 300, 0, 0, 24, 250)};
    for (int i = 0; i < walls.length; i++) {
      walls [i].setWallAtEnd(walls [(i + 1) % 4]);
      walls [(i + 1) % 4].setWallAtStart(walls [i]);
      home.addWall(walls [i]);
    }

    System.out.println("A. Click in door and window mode");
    controller.setMode(PlanController.Mode.DOOR_OR_WINDOW_CREATION);
    check(controller.getMode() == PlanController.Mode.DOOR_OR_WINDOW_CREATION, "mode is DOOR_OR_WINDOW_CREATION");
    check(controller.getSelectedOpeningTemplate() != null, "a template is selected: " + controller.getSelectedOpeningTemplate());
    controller.moveMouse(100, 6);
    controller.pressMouse(100, 6, 1, false, false);
    controller.releaseMouse(100, 6);
    check(home.getFurniture().size() == 1, "1 door added (got " + home.getFurniture().size() + ")");
    HomePieceOfFurniture door = lastPiece(home);
    check(door instanceof HomeDoorOrWindow && ((HomeDoorOrWindow)door).isBoundToWall(), "door is bound to wall");
    check(near(door.getWidth(), 88.5), "door width = template width 88.5 (got " + door.getWidth() + ")");
    double [] doorX = range(door, 0);
    check(near((doorX [0] + doorX [1]) / 2, 100), "door centered on the mouse (x " + doorX [0] + " - " + doorX [1] + ")");
    check(Math.abs(Math.sin(door.getAngle())) < 1E-3, "door parallel to the wall (angle " + door.getAngle() + ")");
    check(home.getSelectedItems().contains(door), "new door is selected");
    undoManager.undo();
    check(home.getFurniture().isEmpty(), "undo removes the door");
    undoManager.redo();
    check(home.getFurniture().size() == 1, "redo adds it again");

    System.out.println("B. Direct entry in door and window mode");
    controller.moveMouse(300, 6);
    type(planComponent, "35");
    controller.updateEditableProperty(PlanController.EditableProperty.WIDTH, 101f);
    controller.setEditionActivated(false); // Enter
    check(home.getFurniture().size() == 2, "second door added with Enter (got " + home.getFurniture().size() + ")");
    HomePieceOfFurniture door2 = lastPiece(home);
    double [] door2X = range(door2, 0);
    check(near(door2X [1], 388 - 35), "35 cm from the closest inner corner (right edge " + door2X [1] + ")");
    check(near(door2.getWidth(), 101), "typed width 101 (got " + door2.getWidth() + ")");
    check(controller.getMode() == PlanController.Mode.DOOR_OR_WINDOW_CREATION, "still in door and window mode");

    System.out.println("C. Width given by a drag along the wall");
    controller.moveMouse(150, 294);
    controller.pressMouse(150, 294, 1, false, false);
    controller.moveMouse(200, 294);
    controller.moveMouse(250.4f, 296);
    controller.releaseMouse(250.4f, 296);
    check(home.getFurniture().size() == 3, "third door added by drag (got " + home.getFurniture().size() + ")");
    HomePieceOfFurniture door3 = lastPiece(home);
    double [] door3X = range(door3, 0);
    check(near(door3X [0], 150) && near(door3X [1], 250.4), "door from 150 to 250.4 (got " + door3X [0] + " - " + door3X [1] + ")");
    double [] door3Y = range(door3, 1);
    check(door3Y [0] < 300 && door3Y [1] > 288, "door in the top wall (y " + door3Y [0] + " - " + door3Y [1] + ")");

    System.out.println("D. Templates");
    controller.selectNextOpeningTemplate(3); // Fenster 100x125
    check(controller.getSelectedOpeningTemplate().getElevation() == 90, "window template selected: " + controller.getSelectedOpeningTemplate());
    controller.moveMouse(6, 150);
    controller.pressMouse(6, 150, 1, false, false);
    controller.releaseMouse(6, 150);
    HomePieceOfFurniture window = lastPiece(home);
    check(window.isDoorOrWindow() && near(window.getElevation(), 90) && near(window.getWidth(), 100) && near(window.getHeight(), 125),
        "window 100 x 125, sill 90 (got " + window.getWidth() + " x " + window.getHeight() + ", " + window.getElevation() + ")");
    double [] windowY = range(window, 1);
    check(near((windowY [0] + windowY [1]) / 2, 150), "window centered on the mouse in the left wall");
    controller.selectNextOpeningTemplate(-3);

    if (outputDir != null) {
      controller.moveMouse(250, 300);
      render(planComponent, new File(outputDir, "openings-preview.png"));
    }

    System.out.println("E. Direct entry of a selected door");
    controller.setMode(PlanController.Mode.SELECTION);
    home.setSelectedItems(Arrays.asList(new Selectable [] {door}));
    type(planComponent, "60");
    controller.setEditionActivated(false);
    doorX = range(door, 0);
    check(near(doorX [0], 12 + 60), "door moved 60 cm from the left inner corner (left edge " + doorX [0] + ")");
    check(near(doorX [1] - doorX [0], 88.5), "door width unchanged");
    undoManager.undo();
    doorX = range(door, 0);
    check(near((doorX [0] + doorX [1]) / 2, 100), "undo moves it back (x " + doorX [0] + ")");
    home.setSelectedItems(Arrays.asList(new Selectable [] {door}));
    controller.setEditionActivated(true); // Enter starts direct entry too
    controller.updateEditableProperty(PlanController.EditableProperty.DISTANCE, 20f);
    controller.escape();
    doorX = range(door, 0);
    check(near((doorX [0] + doorX [1]) / 2, 100), "Esc cancels the direct entry");
    check(controller.getMode() == PlanController.Mode.SELECTION, "back in selection mode");

    System.out.println("F. Flips");
    home.setSelectedItems(Arrays.asList(new Selectable [] {door}));
    boolean mirrored = door.isModelMirrored();
    controller.flipSelectedDoorsOrWindowsHinge();
    check(door.isModelMirrored() != mirrored, "F switches the hinge side");
    undoManager.undo();
    check(door.isModelMirrored() == mirrored, "undo restores it");
    float angle = door.getAngle();
    float y = door.getY();
    doorX = range(door, 0);
    controller.flipSelectedDoorsOrWindowsOpening();
    double angleDifference = Math.abs(Math.IEEEremainder(door.getAngle() - angle - Math.PI, 2 * Math.PI));
    check(angleDifference < 1E-4, "Shift F turns the door by 180 degrees");
    check(near(door.getY(), -y), "door center reflected across the wall axis (y " + y + " -> " + door.getY() + ")");
    double [] flippedX = range(door, 0);
    check(near(flippedX [0], doorX [0]) && near(flippedX [1], doorX [1]), "door stays at the same place along the wall");
    check(door.isModelMirrored() != mirrored, "hinge stays at the same wall end (model mirrored)");
    undoManager.undo();
    check(near(door.getY(), y) && door.getAngle() == angle, "undo restores the opening side");

    if (outputDir != null) {
      home.setSelectedItems(Arrays.asList(new Selectable [0]));
      MouseEvent ev = new MouseEvent(planComponent, MouseEvent.MOUSE_MOVED, 0, 0,
          (int)((200 - planComponent.convertXPixelToModel(0)) * planComponent.getScale()),
          (int)((4 - planComponent.convertYPixelToModel(0)) * planComponent.getScale()), 0, false);
      for (MouseMotionListener listener : planComponent.getMouseMotionListeners()) {
        listener.mouseMoved(ev);
      }
      render(planComponent, new File(outputDir, "openings-hover.png"));
      planComponent.setWallLengthsVisible(true);
      render(planComponent, new File(outputDir, "openings-all.png"));
    }
  }

  private static void render(PlanComponent plan, File file) throws Exception {
    plan.setSize(plan.getPreferredSize());
    BufferedImage image = new BufferedImage(plan.getWidth(), plan.getHeight(), BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = image.createGraphics();
    plan.paint(g2D);
    g2D.dispose();
    ImageIO.write(image, "png", file);
    System.out.println("  wrote " + file);
  }
}
