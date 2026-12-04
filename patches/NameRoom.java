import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.io.HomeFileRecorder;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Room;

/**
 * Names the room containing a point. Names may use backslash-u escapes for non-ASCII characters.
 * Usage: NameRoom in.sh3d out.sh3d x,y name [x,y name ...]
 */
public class NameRoom {
  static String unescape(String s) {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < s.length(); i++) {
      if (s.charAt(i) == '\\' && i + 5 < s.length() && s.charAt(i + 1) == 'u') {
        b.append((char)Integer.parseInt(s.substring(i + 2, i + 6), 16));
        i += 5;
      } else {
        b.append(s.charAt(i));
      }
    }
    return b.toString();
  }

  public static void main(String [] args) throws Exception {
    Home home = new HomeFileRecorder().readHome(args [0]);
    for (int i = 2; i + 1 < args.length; i += 2) {
      String [] xy = args [i].split(",");
      boolean found = false;
      for (Room room : home.getRooms()) {
        if (room.containsPoint(Float.parseFloat(xy [0]), Float.parseFloat(xy [1]), 0)) {
          room.setName(unescape(args [i + 1]));
          System.out.printf("%s: %.2f m2%n", args [i + 1], room.getArea() / 10000);
          found = true;
        }
      }
      if (!found) System.out.println("no room at " + args [i]);
    }
    new HomeFileRecorder(9, false, new DefaultUserPreferences(), false, true, true).writeHome(home, args [1]);
  }
}
