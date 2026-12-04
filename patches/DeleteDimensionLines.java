import java.util.ArrayList;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.io.HomeFileRecorder;
import com.eteks.sweethome3d.model.DimensionLine;
import com.eteks.sweethome3d.model.Home;

/** Deletes all dimension lines. Usage: DeleteDimensionLines in.sh3d out.sh3d */
public class DeleteDimensionLines {
  public static void main(String [] args) throws Exception {
    Home home = new HomeFileRecorder().readHome(args [0]);
    for (DimensionLine dim : new ArrayList<DimensionLine>(home.getDimensionLines())) {
      System.out.printf("deleted dimension line %.1f%n", dim.getLength());
      home.deleteDimensionLine(dim);
    }
    new HomeFileRecorder(9, false, new DefaultUserPreferences(), false, true, true).writeHome(home, args [1]);
  }
}
