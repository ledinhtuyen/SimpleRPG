package game.manager;

import java.awt.Graphics;
import java.util.ArrayList;

import game.entities.Entity;
import game.entities.Player;
import game.entities.monsters.Monster;

public class EntityManager {
	private ArrayList<Entity> entities;

	private Player player;

	public EntityManager() {
		entities = new ArrayList<Entity>();
	}

	public void render(Graphics g) {
		for (Entity e : entities) {
			e.render(g);
		}
	}

	public void update() {
		for (Entity e : entities) {
			e.update();
		}
		// Gỡ quái đã chết để không còn cản đường / nhận đạn
		entities.removeIf(e -> !e.isActive() && !(e instanceof Player));
	}

	public void addEntity(Entity e) {
		entities.add(e);
	}

	public int countMonsters() {
		int n = 0;
		for (Entity e : entities) {
			if (e instanceof Monster && e.isActive())
				n++;
		}
		return n;
	}

	public Player getPlayer() {
		return player;
	}

	public void setPlayer(Player player) {
		this.player = player;
	}

	public ArrayList<Entity> getEntities() {
		return entities;
	}
}
