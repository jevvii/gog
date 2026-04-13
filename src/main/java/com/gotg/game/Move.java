package com.gotg.game;

import java.awt.Point;

public record Move(Point from, Point to, MoveType type) {}