import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.io.HomeFileRecorder;
import com.eteks.sweethome3d.model.Home;

/** Re-saves homes like the application does (with Home.xml entry). Usage: Resave file.sh3d ... */
public class Resave {
  public static void main(String [] args) throws Exception {
    HomeFileRecorder recorder = new HomeFileRecorder(9, false, new DefaultUserPreferences(), false, true, true);
    for (String file : args) {
      Home home = new HomeFileRecorder().readHome(file);
      recorder.writeHome(home, file);
      System.out.println("resaved " + file);
    }
  }
}
