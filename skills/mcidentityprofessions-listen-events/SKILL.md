---
name: mcidentityprofessions-listen-events
description: Lets another plugin react to or stop a change in MCIdentityProfessions, such as putting a profession on, taking it off. Use it when your plugin has its own rule for who may change what.
metadata:
  tags: agents/skill plugin/mcidentityprofessions
  updated: "2026-12-24"
---

# Listen to MCIdentityProfessions Events

Handles the two events of MCIdentityProfessions. Each one is fired before the change and can be cancelled.

## When to Use

- A player must meet a condition of your plugin before they wear a profession, such as a finished quest.
- Your plugin must know that a player is about to change profession.

Not for running something as long as a profession is worn: an event says nothing about a join, a quit or a death.

## Prerequisites

- MCIdentityProfessions 0.1.0 or newer and its required plugins MCIdentity and MCLibs on the server.
- Java 25.
- The `plugin.yml` of your plugin has `softdepend: [MCIdentityProfessions]`, so MCIdentityProfessions starts first when the server has it.
- Your `build.gradle` has the libraries. The credentials are a GitHub user name and a token with `read:packages`, in the environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN`:

   ```groovy
   repositories {
       // The second one holds MCIdentity, which comes with MCIdentityProfessions.
       for (repository in ['MCOriax/mcidentity-professions', 'MCOriax/mcidentity']) {
           maven {
               url = "https://maven.pkg.github.com/${repository}"
               credentials {
                   username = System.getenv('GITHUB_ACTOR')
                   password = System.getenv('GITHUB_TOKEN')
               }
           }
       }
   }

   dependencies {
       compileOnly 'io.github.mcoriax:mcidentity-professions-bukkit:0.6.0'
   }
   ```

   Never shade them into your jar.

## Steps

1. Add the listener. It must be a class of its own, because it names classes of MCIdentityProfessions:

   ```java
   package com.example.myplugin;

   import io.github.mcoriax.mcidentityprofessions.bukkit.event.MCProfessionEquipEvent;
   import io.github.mcoriax.mcidentityprofessions.bukkit.event.MCProfessionUnequipEvent;
   import org.bukkit.event.EventHandler;
   import org.bukkit.event.Listener;

   public final class ProfessionListener implements Listener {

       @EventHandler(ignoreCancelled = true)
       public void onEquip(MCProfessionEquipEvent event) {
           if (event.getProfessionCode().equals("knight") && !event.getPlayer().hasPermission("myplugin.trained")) {
               event.setCancelled(true);
               event.getPlayer().sendMessage("Finish the training of the knights first.");
           }
       }

       @EventHandler(ignoreCancelled = true)
       public void onUnequip(MCProfessionUnequipEvent event) {
           if (event.getPlayer().hasPermission("myplugin.in_arena")) {
               event.setCancelled(true);
               event.getPlayer().sendMessage("Not while you fight.");
           }
       }
   }
   ```

2. Register it in `onEnable`, only when the server has MCIdentityProfessions:

   ```java
   if (getServer().getPluginManager().isPluginEnabled("MCIdentityProfessions")) {
       getServer().getPluginManager().registerEvents(new ProfessionListener(), this);
   }
   ```

## Events

All are in the package `io.github.mcoriax.mcidentityprofessions.bukkit.event`.

| Event | Fired before | Values |
|---|---|---|
| `MCProfessionEquipEvent` | A player puts a profession on, also in place of another | `getPlayer()`, `getProfessionCode()`, `getPreviousProfession()` |
| `MCProfessionUnequipEvent` | A player takes a profession off and goes back to `player` | `getPlayer()`, `getProfessionCode()` |

- MCIdentityProfessions sends no message when you cancel. Tell the player why.
- They are fired for what a player does with the command or the menu. A plugin that changes a profession in code fires none.
- The change is not made yet, and a later listener can still cancel it.

## Without the Plugin

The listener is not registered, and your plugin runs as before.

## Verification

1. Without the permission `myplugin.trained`, run `/profession wear knight`. You see your message, and `/profession check` still shows the old profession.
2. Get the permission and try again. You wear it.
3. Start the server without MCIdentityProfessions. Your plugin starts without an error.
