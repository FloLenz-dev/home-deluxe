/*
 * OpeningTemplate.java
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */
package com.eteks.sweethome3d.viewcontroller;

import java.util.ArrayList;
import java.util.List;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.FurnitureCatalog;
import com.eteks.sweethome3d.model.FurnitureCategory;

/**
 * A door or window template used to place openings quickly in walls:
 * a catalog piece with its own default width, height and elevation.
 */
public class OpeningTemplate {
  private static final String PREFERENCES_NODE = "/com/homedeluxe/openingTemplates";

  private final String name;
  private final String catalogId;
  private final float  width;
  private final float  height;
  private final float  elevation;

  public OpeningTemplate(String name, String catalogId, float width, float height, float elevation) {
    this.name = name;
    this.catalogId = catalogId;
    this.width = width;
    this.height = height;
    this.elevation = elevation;
  }

  /**
   * Returns the name of this template.
   */
  public String getName() {
    return this.name;
  }

  /**
   * Returns the catalog id of the door or window used by this template.
   */
  public String getCatalogId() {
    return this.catalogId;
  }

  /**
   * Returns the width of the opening.
   */
  public float getWidth() {
    return this.width;
  }

  /**
   * Returns the height of the opening.
   */
  public float getHeight() {
    return this.height;
  }

  /**
   * Returns the elevation of the opening (sill height for windows).
   */
  public float getElevation() {
    return this.elevation;
  }

  @Override
  public String toString() {
    return this.name;
  }

  /**
   * Returns the catalog door or window matching this template, or the first door or window
   * of the catalog if the template one doesn't exist.
   */
  public CatalogPieceOfFurniture getCatalogPiece(FurnitureCatalog catalog) {
    CatalogPieceOfFurniture firstDoorOrWindow = null;
    for (FurnitureCategory category : catalog.getCategories()) {
      for (CatalogPieceOfFurniture piece : category.getFurniture()) {
        if (piece.isDoorOrWindow()) {
          if (this.catalogId != null
              && this.catalogId.equals(piece.getId())) {
            return piece;
          } else if (firstDoorOrWindow == null) {
            firstDoorOrWindow = piece;
          }
        }
      }
    }
    return firstDoorOrWindow;
  }

  /**
   * Returns the default templates.
   */
  public static List<OpeningTemplate> getDefaultTemplates() {
    List<OpeningTemplate> templates = new ArrayList<OpeningTemplate>();
    templates.add(new OpeningTemplate("T\u00fcr 88,5", "eTeks#door", 88.5f, 201f, 0));
    templates.add(new OpeningTemplate("T\u00fcr 101", "eTeks#door", 101f, 201f, 0));
    templates.add(new OpeningTemplate("Haust\u00fcr 101", "eTeks#frontDoor", 101f, 213.5f, 0));
    templates.add(new OpeningTemplate("Fenster 100\u00d7125", "eTeks#window85x123", 100f, 125f, 90f));
    templates.add(new OpeningTemplate("Fenster 125\u00d7125", "eTeks#doubleWindow126x123", 125f, 125f, 90f));
    templates.add(new OpeningTemplate("Balkont\u00fcr 90\u00d7210", "eTeks#frenchWindow85x200", 90f, 210f, 0));
    return templates;
  }

  /**
   * Reads the templates saved by the user, or returns the default ones.
   */
  public static List<OpeningTemplate> readTemplates() {
    try {
      Preferences node = Preferences.userRoot().node(PREFERENCES_NODE);
      int count = node.getInt("count", -1);
      if (count >= 0) {
        List<OpeningTemplate> templates = new ArrayList<OpeningTemplate>();
        for (int i = 0; i < count; i++) {
          String name = node.get("name." + i, null);
          if (name != null) {
            templates.add(new OpeningTemplate(name, node.get("catalogId." + i, null),
                node.getFloat("width." + i, 90), node.getFloat("height." + i, 200),
                node.getFloat("elevation." + i, 0)));
          }
        }
        return templates;
      }
    } catch (RuntimeException ex) {
      // Use default templates
    }
    return getDefaultTemplates();
  }

  /**
   * Saves the given templates for the next sessions.
   */
  public static void writeTemplates(List<OpeningTemplate> templates) {
    try {
      Preferences node = Preferences.userRoot().node(PREFERENCES_NODE);
      node.clear();
      node.putInt("count", templates.size());
      for (int i = 0; i < templates.size(); i++) {
        OpeningTemplate template = templates.get(i);
        node.put("name." + i, template.getName());
        if (template.getCatalogId() != null) {
          node.put("catalogId." + i, template.getCatalogId());
        }
        node.putFloat("width." + i, template.getWidth());
        node.putFloat("height." + i, template.getHeight());
        node.putFloat("elevation." + i, template.getElevation());
      }
      node.flush();
    } catch (BackingStoreException ex) {
      // Templates won't be kept
    } catch (RuntimeException ex) {
      // Templates won't be kept
    }
  }
}
