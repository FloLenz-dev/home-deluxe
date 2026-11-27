# -*- coding: utf-8 -*-
"""
Home Deluxe patch for Sweet Home 3D 7.6.1: faster drawing of measured floor plans.

1. Walls: while drawing a wall, just type its length (direct entry), press Enter,
   the wall is fixed and drawing continues with the next wall in mouse direction.
2. Rooms: drag a rectangle in room mode, or click a corner and type width (Tab) depth,
   Enter -> rectangular room whose size is the INNER size, with walls built around it.
   Hold Ctrl when pressing the mouse to create only the room without walls.

Source files are ISO-8859-1 encoded, so they are read and written as latin-1.
Run: python patch_quick_drawing.py <path to SweetHome3D-x.y-src/src>
"""
import sys, os

ROOT = sys.argv[1]
PKG = os.path.join(ROOT, "com", "eteks", "sweethome3d")


def patch(rel_path, replacements):
    path = os.path.join(PKG, rel_path)
    with open(path, "r", encoding="latin-1", newline="") as f:
        text = f.read()
    for old, new in replacements:
        count = text.count(old)
        if count != 1:
            raise SystemExit("%s: expected 1 occurrence, found %d of:\n%s" % (rel_path, count, old))
        text = text.replace(old, new)
    with open(path, "w", encoding="latin-1", newline="") as f:
        f.write(text)
    print("patched", rel_path)


# ---------------------------------------------------------------- PlanController
pc_path = os.path.join(PKG, "viewcontroller", "PlanController.java")
with open(pc_path, "r", encoding="latin-1", newline="") as f:
    pc = f.read()

# Move the body of WallDrawingState#createWallsAroundRoom to a PlanController method
# so that the rectangle room tool can reuse it.
start_marker = "    private void createWallsAroundRoom(Room room) {\n"
end_marker = "    private void validateDrawnWalls() {\n"
s = pc.index(start_marker)
e = pc.index(end_marker)
body = pc[s:e]
assert body.count("this.newWalls") == 4, body.count("this.newWalls")
moved = body.replace("this.newWalls", "newWalls").replace(
    start_marker, "  private void addWallsAroundRoom(Room room, List<Wall> newWalls) {\n")
# dedent by 2 spaces (method moves from inner class to outer class)
moved = "\n".join(line[2:] if line.startswith("  ") else line for line in moved.split("\n"))
moved = ("  /**\n"
         "   * Creates walls around the given <code>room</code> and adds them to <code>newWalls</code>.\n"
         "   * Room sides are considered as the inner sides of the new walls.\n"
         "   */\n") + moved
pc = pc[:s] + ("    private void createWallsAroundRoom(Room room) {\n"
               "      addWallsAroundRoom(room, this.newWalls);\n"
               "    }\n\n") + pc[e:]
with open(pc_path, "w", encoding="latin-1", newline="") as f:
    f.write(pc)

patch("viewcontroller/PlanController.java", [
    # New editable properties for rectangle rooms
    ("  public static enum EditableProperty {X, Y, LENGTH, DIAGONAL, ANGLE, THICKNESS, OFFSET, ARC_EXTENT}",
     "  public static enum EditableProperty {X, Y, LENGTH, DIAGONAL, ANGLE, THICKNESS, OFFSET, ARC_EXTENT, WIDTH, DEPTH}"),

    # Public API used by the view
    ("""  public void updateEditableProperty(EditableProperty editableProperty, Object value) {
    this.state.updateEditableProperty(editableProperty, value);
  }
""",
     """  public void updateEditableProperty(EditableProperty editableProperty, Object value) {
    this.state.updateEditableProperty(editableProperty, value);
  }

  /**
   * Starts the direct entry of measures with the keyboard, when the user types
   * a number while drawing a wall or a room.
   * @return <code>true</code> if the current state accepted direct entry,
   *         in which case the view displays editable fields in its tool tip.
   */
  public boolean startDirectEntry() {
    return this.state.startDirectEntry();
  }

  private boolean roomDrawingStartedWithMousePress;
"""),

    # Base state
    ("""    public void updateEditableProperty(EditableProperty editableField, Object value) {
    }

    public void pressMouse(float x, float y, int clickCount,
                           boolean shiftDown, boolean duplicationActivated) {
    }
""",
     """    public void updateEditableProperty(EditableProperty editableField, Object value) {
    }

    public boolean startDirectEntry() {
      return false;
    }

    public void pressMouse(float x, float y, int clickCount,
                           boolean shiftDown, boolean duplicationActivated) {
    }
"""),

    # Decorator
    ("""      this.state.updateEditableProperty(editableField, value);
    }

    @Override
    public void pressMouse(float x, float y, int clickCount,
                           boolean shiftDown, boolean duplicationActivated) {
      this.state.pressMouse(x, y, clickCount, shiftDown, duplicationActivated);
    }
""",
     """      this.state.updateEditableProperty(editableField, value);
    }

    @Override
    public boolean startDirectEntry() {
      return this.state.startDirectEntry();
    }

    @Override
    public void pressMouse(float x, float y, int clickCount,
                           boolean shiftDown, boolean duplicationActivated) {
      this.state.pressMouse(x, y, clickCount, shiftDown, duplicationActivated);
    }
"""),

    # Put the moved method in outer class, just before WallResizeState
    ("""  /**
   * Wall resize state. This state manages wall resizing.
   */
""",
     moved + """  /**
   * Wall resize state. This state manages wall resizing.
   */
"""),

    # ---------- WallDrawingState: direct length entry
    ("""    private long             lastWallCreationTime;
    private Float            wallArcExtent;
""",
     """    private long             lastWallCreationTime;
    private Float            wallArcExtent;
    private boolean          directEntryActive;
    private Float            directEntryLength;
"""),

    ("""    @Override
    public void setMode(Mode mode) {
      // Escape current creation and change state to matching mode
      escape();
      if (mode == Mode.SELECTION) {
        setState(getSelectionState());
      } else if (mode == Mode.PANNING) {
        setState(getPanningState());
      } else if (mode == Mode.ROOM_CREATION) {""",
     """    @Override
    public void setMode(Mode mode) {
      // Escape current creation and change state to matching mode
      this.directEntryActive = false;
      escape();
      if (mode == Mode.SELECTION) {
        setState(getSelectionState());
      } else if (mode == Mode.PANNING) {
        setState(getPanningState());
      } else if (mode == Mode.ROOM_CREATION) {"""),

    ("""      this.newWalls = new ArrayList<Wall>();
      this.lastWallCreationTime = -1;
      deselectAll();""",
     """      this.newWalls = new ArrayList<Wall>();
      this.lastWallCreationTime = -1;
      this.directEntryActive = false;
      this.directEntryLength = null;
      deselectAll();"""),

    ("""      } else {
        xEnd = x;
        yEnd = y;
      }

      // If current wall doesn't exist
      if (this.newWall == null) {""",
     """      } else {
        xEnd = x;
        yEnd = y;
      }

      if (this.directEntryActive
          && this.directEntryLength != null) {
        // Keep the typed length and use mouse location only for direction
        double dx = xEnd - this.xStart;
        double dy = yEnd - this.yStart;
        double distance = Math.sqrt(dx * dx + dy * dy);
        double angle;
        if (distance > 1E-3) {
          angle = Math.atan2(dy, dx);
        } else if (this.lastWall != null
                   && this.lastWall.getStartPointToEndPointDistance() > 0) {
          // Continue in the direction of the previous wall
          angle = Math.atan2(this.lastWall.getYEnd() - this.lastWall.getYStart(),
              this.lastWall.getXEnd() - this.lastWall.getXStart());
        } else {
          angle = 0;
        }
        xEnd = (float)(this.xStart + this.directEntryLength * Math.cos(angle));
        yEnd = (float)(this.yStart + this.directEntryLength * Math.sin(angle));
      }

      // If current wall doesn't exist
      if (this.newWall == null) {"""),

    ("""      if (feedbackDisplayed) {
        planView.setToolTipFeedback(getToolTipFeedbackText(this.newWall, false), x, y);
        planView.setAlignmentFeedback(Wall.class, this.newWall, xEnd, yEnd, false);
        showWallAngleFeedback(this.newWall, false);
      }
""",
     """      if (feedbackDisplayed) {
        if (!this.directEntryActive) {
          // Don't replace the tool tip that displays the typed length
          planView.setToolTipFeedback(getToolTipFeedbackText(this.newWall, false), x, y);
        }
        planView.setAlignmentFeedback(Wall.class, this.newWall, xEnd, yEnd, false);
        showWallAngleFeedback(this.newWall, false);
      }
"""),

    ("""    @Override
    public void pressMouse(float x, float y, int clickCount,
                           boolean shiftDown, boolean duplicationActivated) {
      if (clickCount == 2) {
        Selectable selectableItem = getSelectableItemAt(x, y);
        if (this.newWalls.size() == 0
            && selectableItem instanceof Room) {""",
     """    @Override
    public boolean startDirectEntry() {
      if (this.directEntryActive
          || this.wallArcExtent != null
          || this.roundWall
          || getPointerTypeLastMousePress() == View.PointerType.TOUCH) {
        return false;
      }
      if (this.newWall == null) {
        // May happen if the user clicked to end the previous wall without moving the mouse
        moveMouse(getXLastMouseMove(), getYLastMouseMove());
        if (this.newWall == null) {
          return false;
        }
      }
      this.directEntryActive = true;
      this.directEntryLength = null;
      PlanView planView = getView();
      planView.deleteToolTipFeedback();
      planView.setToolTipEditedProperties(new EditableProperty [] {EditableProperty.LENGTH},
          new Object [] {null}, this.newWall.getXEnd(), this.newWall.getYEnd());
      return true;
    }

    /**
     * Ends direct entry and returns <code>true</code> if a valid length was typed.
     */
    private boolean stopDirectEntry() {
      boolean validLength = this.directEntryLength != null;
      this.directEntryActive = false;
      this.directEntryLength = null;
      getView().deleteToolTipFeedback();
      return validLength;
    }

    @Override
    public void pressMouse(float x, float y, int clickCount,
                           boolean shiftDown, boolean duplicationActivated) {
      if (this.directEntryActive) {
        // A click validates the wall with the typed length
        stopDirectEntry();
      }
      if (clickCount == 2) {
        Selectable selectableItem = getSelectableItemAt(x, y);
        if (this.newWalls.size() == 0
            && selectableItem instanceof Room) {"""),

    ("""    @Override
    public void setEditionActivated(boolean editionActivated) {
      PlanView planView = getView();
      if (editionActivated) {
        planView.deleteFeedback();
        if (this.newWalls.size() == 0
            && this.wallEndAtStart == null""",
     """    @Override
    public void setEditionActivated(boolean editionActivated) {
      PlanView planView = getView();
      if (!editionActivated && this.directEntryActive) {
        // Enter typed after a direct length entry
        if (stopDirectEntry()
            && this.newWall != null
            && this.newWall.getStartPointToEndPointDistance() > 0) {
          Wall wallStartAtEnd = this.wallStartAtEnd;
          Wall wallEndAtEnd = this.wallEndAtEnd;
          endWallCreation();
          if (wallStartAtEnd != null || wallEndAtEnd != null) {
            // The new wall reached the free end of a wall: join them and stop drawing
            joinNewWallEndToWall(this.lastWall, wallStartAtEnd, wallEndAtEnd);
            validateDrawnWalls();
            return;
          }
        }
        // Continue drawing the next wall with the mouse
        moveMouse(getXLastMouseMove(), getYLastMouseMove());
        return;
      }
      if (editionActivated) {
        planView.deleteFeedback();
        if (this.newWalls.size() == 0
            && this.wallEndAtStart == null"""),

    ("""    @Override
    public void updateEditableProperty(EditableProperty editableProperty, Object value) {
      if (this.newWall == null) {
        float maximumLength = preferences.getLengthUnit().getMaximumLength();
        // Update start point of the first wall""",
     """    @Override
    public void updateEditableProperty(EditableProperty editableProperty, Object value) {
      if (this.directEntryActive) {
        if (editableProperty == EditableProperty.LENGTH) {
          if (value instanceof Number
              && ((Number)value).floatValue() > 0) {
            this.directEntryLength = Math.min(((Number)value).floatValue(),
                preferences.getLengthUnit().getMaximumLength());
          } else {
            this.directEntryLength = null;
          }
          moveMouse(getXLastMouseMove(), getYLastMouseMove());
        }
        return;
      }
      if (this.newWall == null) {
        float maximumLength = preferences.getLengthUnit().getMaximumLength();
        // Update start point of the first wall"""),

    ("""    @Override
    public void escape() {
      if (this.newWall != null) {
        // Delete current created wall
        home.deleteWall(this.newWall);
        this.newWalls.remove(this.newWall);
      }
      validateDrawnWalls();
    }
""",
     """    @Override
    public void escape() {
      if (this.directEntryActive) {
        // Cancel only the typed length
        stopDirectEntry();
        moveMouse(getXLastMouseMove(), getYLastMouseMove());
        return;
      }
      if (this.newWall != null) {
        // Delete current created wall
        home.deleteWall(this.newWall);
        this.newWalls.remove(this.newWall);
      }
      validateDrawnWalls();
    }
"""),

    ("""      this.wallStartAtStart = null;
      this.wallEndAtStart = null;
      this.newWall = null;
      this.wallArcExtent = null;
      this.wallStartAtEnd = null;
      this.wallEndAtEnd = null;
      this.lastWall = null;
      this.oldSelection = null;
      this.newWalls = null;
    }""",
     """      this.wallStartAtStart = null;
      this.wallEndAtStart = null;
      this.newWall = null;
      this.wallArcExtent = null;
      this.wallStartAtEnd = null;
      this.wallEndAtEnd = null;
      this.lastWall = null;
      this.oldSelection = null;
      this.newWalls = null;
      this.directEntryActive = false;
      this.directEntryLength = null;
    }"""),

    # ---------- RoomCreationState: remember that drawing started with a mouse press
    ("""    public void pressMouse(float x, float y, int clickCount,
                           boolean shiftDown, boolean duplicationActivated) {
      // Change state to RoomDrawingState
      setState(getRoomDrawingState());""",
     """    public void pressMouse(float x, float y, int clickCount,
                           boolean shiftDown, boolean duplicationActivated) {
      // Change state to RoomDrawingState
      roomDrawingStartedWithMousePress = getPointerTypeLastMousePress() != View.PointerType.TOUCH;
      setState(getRoomDrawingState());"""),

    # ---------- RoomDrawingState: rectangle rooms
    ("""    private boolean                alignmentActivated;
    private long                   lastPointCreationTime;

    @Override
    public Mode getMode() {
      return Mode.ROOM_CREATION;
    }
""",
     """    private boolean                alignmentActivated;
    private long                   lastPointCreationTime;
    private boolean                mouseButtonDown;
    private boolean                rectangleDrag;
    private boolean                rectangleEntry;
    private Float                  rectangleWidth;
    private Float                  rectangleDepth;
    private float                  xRectangleStart;
    private float                  yRectangleStart;

    @Override
    public Mode getMode() {
      return Mode.ROOM_CREATION;
    }
"""),

    ("""          getView().setAlignmentFeedback(Room.class, null,
              this.xPreviousPoint, this.yPreviousPoint, false);
        }
      }
      deselectAll();
    }
""",
     """          getView().setAlignmentFeedback(Room.class, null,
              this.xPreviousPoint, this.yPreviousPoint, false);
        }
      }
      deselectAll();
      this.mouseButtonDown = roomDrawingStartedWithMousePress;
      roomDrawingStartedWithMousePress = false;
      this.rectangleDrag = false;
      this.rectangleEntry = false;
      this.rectangleWidth = null;
      this.rectangleDepth = null;
      this.xRectangleStart = this.xPreviousPoint;
      this.yRectangleStart = this.yPreviousPoint;
    }

    /**
     * Returns the corner of a dragged rectangle room, magnetized if magnetism is enabled.
     */
    private float [] getMagnetizedRectangleCorner(float x, float y) {
      if (this.magnetismEnabled && !this.alignmentActivated) {
        PointMagnetizedToClosestWallOrRoomPoint point = this.newRoom != null
            ? new PointMagnetizedToClosestWallOrRoomPoint(this.newRoom, 2, x, y)
            : new PointMagnetizedToClosestWallOrRoomPoint(x, y);
        if (point.isMagnetized()) {
          return new float [] {point.getX(), point.getY()};
        }
        LengthUnit lengthUnit = preferences.getLengthUnit();
        float maxDelta = getView().getPixelLength() * 4;
        float width = lengthUnit.getMagnetizedLength(Math.abs(x - this.xRectangleStart), maxDelta);
        float depth = lengthUnit.getMagnetizedLength(Math.abs(y - this.yRectangleStart), maxDelta);
        return new float [] {this.xRectangleStart + Math.signum(x - this.xRectangleStart) * width,
                             this.yRectangleStart + Math.signum(y - this.yRectangleStart) * depth};
      } else {
        return new float [] {x, y};
      }
    }

    /**
     * Updates the new room as a rectangle between the start point and (<code>xEnd</code>, <code>yEnd</code>).
     */
    private void setRectangleRoom(float xEnd, float yEnd) {
      float x0 = this.xRectangleStart;
      float y0 = this.yRectangleStart;
      float [][] points = {{x0, y0}, {xEnd, y0}, {xEnd, yEnd}, {x0, yEnd}};
      if (this.newRoom == null) {
        this.newRoom = createAndSelectRoom(x0, y0, xEnd, y0);
      }
      this.newRoom.setPoints(points);
      PlanView planView = getView();
      if (feedbackDisplayed) {
        planView.setAlignmentFeedback(Room.class, this.newRoom, xEnd, yEnd, false);
        float offset = 20 / planView.getScale();
        List<DimensionLine> dimensionLines = new ArrayList<DimensionLine>(2);
        if (xEnd != x0) {
          float [] p1 = xEnd > x0 ? points [0] : points [1];
          float [] p2 = xEnd > x0 ? points [1] : points [0];
          dimensionLines.add(getDimensionLineBetweenPoints(p1, p2, yEnd > y0 ? offset : -offset, false));
        }
        if (yEnd != y0) {
          float [] p1 = yEnd > y0 ? points [3] : points [0];
          float [] p2 = yEnd > y0 ? points [0] : points [3];
          dimensionLines.add(getDimensionLineBetweenPoints(p1, p2, xEnd > x0 ? offset : -offset, false));
        }
        planView.setDimensionLinesFeedback(dimensionLines);
      }
      planView.makePointVisible(xEnd, yEnd);
    }

    private String getRectangleToolTipFeedbackText() {
      float [][] points = this.newRoom.getPoints();
      java.text.Format lengthFormat = preferences.getLengthUnit().getFormatWithUnit();
      String text = "<html>" + String.format(preferences.getLocalizedString(PlanController.class, "widthResizeToolTipFeedback"),
              lengthFormat.format(Math.abs(points [1][0] - points [0][0])))
          + "<br>" + String.format(preferences.getLocalizedString(PlanController.class, "depthResizeToolTipFeedback"),
              lengthFormat.format(Math.abs(points [3][1] - points [0][1])));
      java.text.Format areaFormat = preferences.getLengthUnit().getAreaFormatWithUnit();
      if (areaFormat != null) {
        text += "<br>" + areaFormat.format(this.newRoom.getArea());
      }
      return text;
    }

    /**
     * Updates the rectangle room from typed width and depth, using mouse location
     * for missing values and for the direction of the rectangle.
     */
    private void updateRectangleFromEntry(float x, float y) {
      float xSign = x >= this.xRectangleStart ? 1 : -1;
      float ySign = y >= this.yRectangleStart ? 1 : -1;
      float width = this.rectangleWidth != null
          ? this.rectangleWidth
          : Math.max(Math.abs(x - this.xRectangleStart), 1);
      float depth = this.rectangleDepth != null
          ? this.rectangleDepth
          : Math.max(Math.abs(y - this.yRectangleStart), 1);
      setRectangleRoom(this.xRectangleStart + xSign * width, this.yRectangleStart + ySign * depth);
    }

    /**
     * Validates the rectangle room and creates walls around it,
     * except if duplication key (Ctrl / Alt under macOS) was pressed.
     */
    private void validateRectangleRoom() {
      Room room = this.newRoom;
      this.newRoom = null;
      getView().deleteFeedback();
      if (room != null) {
        float [][] points = room.getPoints();
        if (points.length == 4
            && Math.abs(points [1][0] - points [0][0]) >= 1
            && Math.abs(points [3][1] - points [0][1]) >= 1) {
          boolean withWalls = !wasDuplicationActivatedLastMousePress();
          undoSupport.beginUpdate();
          if (withWalls) {
            room.setCeilingVisible(true);
          }
          postCreateRooms(Arrays.asList(new Room [] {room}),
              this.oldSelection, this.oldBasePlanLocked, this.oldAllLevelsSelection);
          if (withWalls) {
            List<Wall> newWalls = new ArrayList<Wall>();
            addWallsAroundRoom(room, newWalls);
            postCreateWalls(newWalls, home.getSelectedItems(),
                home.isBasePlanLocked(), home.isAllLevelsSelection());
          }
          undoSupport.endUpdate();
          selectItem(room);
        } else {
          home.deleteRoom(room);
        }
      }
      setState(getRoomCreationState());
    }

    @Override
    public boolean startDirectEntry() {
      if (this.rectangleDrag
          || this.rectangleEntry
          || (this.newRoom != null && this.newRoom.getPointCount() > 2)
          || getPointerTypeLastMousePress() == View.PointerType.TOUCH) {
        return false;
      }
      if (this.newRoom != null) {
        float [][] points = this.newRoom.getPoints();
        this.xRectangleStart = points [0][0];
        this.yRectangleStart = points [0][1];
      } else {
        this.xRectangleStart = this.xPreviousPoint;
        this.yRectangleStart = this.yPreviousPoint;
      }
      this.rectangleEntry = true;
      this.mouseButtonDown = false;
      this.rectangleWidth = null;
      this.rectangleDepth = null;
      updateRectangleFromEntry(getXLastMouseMove(), getYLastMouseMove());
      PlanView planView = getView();
      planView.deleteToolTipFeedback();
      float [][] points = this.newRoom.getPoints();
      planView.setToolTipEditedProperties(new EditableProperty [] {EditableProperty.WIDTH,
                                                                   EditableProperty.DEPTH},
          new Object [] {null, null}, points [2][0], points [2][1]);
      return true;
    }

    @Override
    public void releaseMouse(float x, float y) {
      this.mouseButtonDown = false;
      if (this.rectangleDrag) {
        this.rectangleDrag = false;
        validateRectangleRoom();
      }
    }
"""),

    ("""    @Override
    public void moveMouse(float x, float y) {
      PlanView planView = getView();
      // Compute the coordinates where current edit room point should be moved
      float xEnd = x;
      float yEnd = y;
      boolean magnetizedPoint = false;""",
     """    @Override
    public void moveMouse(float x, float y) {
      if (this.rectangleEntry) {
        updateRectangleFromEntry(x, y);
        return;
      }
      if (this.mouseButtonDown
          && !this.rectangleDrag
          && Point2D.distance(x, y, this.xRectangleStart, this.yRectangleStart) * getView().getScale() > 10) {
        // Mouse dragged after first press: draw a rectangle room
        this.rectangleDrag = true;
      }
      if (this.rectangleDrag) {
        float [] corner = getMagnetizedRectangleCorner(x, y);
        setRectangleRoom(corner [0], corner [1]);
        if (feedbackDisplayed) {
          getView().setToolTipFeedback(getRectangleToolTipFeedbackText(), x, y);
        }
        return;
      }
      PlanView planView = getView();
      // Compute the coordinates where current edit room point should be moved
      float xEnd = x;
      float yEnd = y;
      boolean magnetizedPoint = false;"""),

    ("""    public void pressMouse(float x, float y, int clickCount,
                           boolean shiftDown, boolean duplicationActivated) {
      if (clickCount == 2) {
        if (this.newRoom == null) {
          // Try to guess the room that contains the point (x,y)""",
     """    public void pressMouse(float x, float y, int clickCount,
                           boolean shiftDown, boolean duplicationActivated) {
      if (this.rectangleEntry) {
        // A click validates the rectangle room
        this.rectangleEntry = false;
        getView().deleteToolTipFeedback();
        validateRectangleRoom();
        return;
      }
      if (clickCount == 2) {
        if (this.newRoom == null) {
          // Try to guess the room that contains the point (x,y)"""),

    ("""    @Override
    public void setEditionActivated(boolean editionActivated) {
      PlanView planView = getView();
      if (editionActivated) {
        planView.deleteFeedback();
        if (this.newRoom == null) {
          // Edit previous point""",
     """    @Override
    public void setEditionActivated(boolean editionActivated) {
      PlanView planView = getView();
      if (this.rectangleEntry) {
        if (!editionActivated
            && this.rectangleWidth != null
            && this.rectangleDepth != null) {
          // Enter typed after width and depth
          this.rectangleEntry = false;
          planView.deleteToolTipFeedback();
          validateRectangleRoom();
        }
        return;
      }
      if (editionActivated) {
        planView.deleteFeedback();
        if (this.newRoom == null) {
          // Edit previous point"""),

    ("""    @Override
    public void updateEditableProperty(EditableProperty editableProperty, Object value) {
      if (this.newRoom == null) {
        float maximumLength = preferences.getLengthUnit().getMaximumLength();""",
     """    @Override
    public void updateEditableProperty(EditableProperty editableProperty, Object value) {
      if (this.rectangleEntry) {
        Float length = null;
        if (value instanceof Number
            && Math.abs(((Number)value).floatValue()) > 0) {
          length = Math.min(Math.abs(((Number)value).floatValue()),
              preferences.getLengthUnit().getMaximumLength());
        }
        if (editableProperty == EditableProperty.WIDTH) {
          this.rectangleWidth = length;
        } else if (editableProperty == EditableProperty.DEPTH) {
          this.rectangleDepth = length;
        }
        updateRectangleFromEntry(getXLastMouseMove(), getYLastMouseMove());
        return;
      }
      if (this.newRoom == null) {
        float maximumLength = preferences.getLengthUnit().getMaximumLength();"""),

    ("""    @Override
    public void escape() {
      if (this.newRoom != null
          && this.newPoint == null) {
        // Remove last currently edited point.
        this.newRoom.removePoint(this.newRoom.getPointCount() - 1);
      }
      validateDrawnRoom();
    }

    @Override
    public void exit() {
      getView().deleteFeedback();
      this.newRoom = null;
      this.newPoint = null;
      this.oldSelection = null;
    }""",
     """    @Override
    public void escape() {
      if (this.rectangleEntry || this.rectangleDrag) {
        // Cancel rectangle room
        this.rectangleEntry = false;
        this.rectangleDrag = false;
        if (this.newRoom != null) {
          home.deleteRoom(this.newRoom);
          this.newRoom = null;
        }
        validateDrawnRoom();
        return;
      }
      if (this.newRoom != null
          && this.newPoint == null) {
        // Remove last currently edited point.
        this.newRoom.removePoint(this.newRoom.getPointCount() - 1);
      }
      validateDrawnRoom();
    }

    @Override
    public void exit() {
      getView().deleteFeedback();
      this.newRoom = null;
      this.newPoint = null;
      this.oldSelection = null;
      this.mouseButtonDown = false;
      this.rectangleDrag = false;
      this.rectangleEntry = false;
    }"""),
])

# ---------------------------------------------------------------- PlanComponent
patch("swing/PlanComponent.java", [
    ("""      createActions(controller);
      installDefaultKeyboardActions();
      setFocusable(true);""",
     """      createActions(controller);
      installDefaultKeyboardActions();
      addDirectEntryKeyListener(controller);
      setFocusable(true);"""),

    ("""  /**
   * Installs default keys bound to actions.
   */
  private void installDefaultKeyboardActions() {""",
     """  /**
   * Adds a key listener that starts direct entry of measures as soon as the user
   * types a number while drawing walls or rooms.
   */
  private void addDirectEntryKeyListener(final PlanController controller) {
    addKeyListener(new java.awt.event.KeyAdapter() {
        @Override
        public void keyTyped(KeyEvent ev) {
          char typedChar = ev.getKeyChar();
          if (toolTipKeyListener == null
              && (Character.isDigit(typedChar) || typedChar == '.' || typedChar == ',')
              && !ev.isControlDown()
              && !ev.isAltDown()
              && !ev.isMetaDown()
              && (controller.getMode() == PlanController.Mode.WALL_CREATION
                  || controller.getMode() == PlanController.Mode.ROOM_CREATION)
              && controller.startDirectEntry()
              && toolTipKeyListener != null) {
            // Forward the typed character to the first edited field
            toolTipKeyListener.keyTyped(ev);
            ev.consume();
          }
        }
      });
  }

  /**
   * Installs default keys bound to actions.
   */
  private void installDefaultKeyboardActions() {"""),
])

# ---------------------------------------------------------------- Labels
patch("swing/package.properties", [
    ("PlanComponent.ARC_EXTENT.editablePropertyLabel.text=Arc extent:\n",
     "PlanComponent.ARC_EXTENT.editablePropertyLabel.text=Arc extent:\n"
     "PlanComponent.WIDTH.editablePropertyLabel.text=Width:\n"
     "PlanComponent.DEPTH.editablePropertyLabel.text=Depth:\n"),
])
patch("swing/package_de.properties", [
    ("PlanComponent.ARC_EXTENT.editablePropertyLabel.text=Bogenwinkel:\n",
     "PlanComponent.ARC_EXTENT.editablePropertyLabel.text=Bogenwinkel:\n"
     "PlanComponent.WIDTH.editablePropertyLabel.text=Breite:\n"
     "PlanComponent.DEPTH.editablePropertyLabel.text=Tiefe:\n"),
])
print("done")
