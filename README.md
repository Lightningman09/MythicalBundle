# MythicalBundle

A bundle that holds passive items like the Mythical Soul and Mythical Feather. Their effects
still work while they're inside, so they don't take up inventory slots.

Right-click the bundle (in hand or in your inventory) to open it. Only allowed items can go
in, and by default only one of each.

## Commands
Permission `mythicalbundle.admin` (op by default):
- `/mbundle give <player> [amount]`
- `/mbundle allow [note]`: allow the item in your hand
- `/mbundle disallow [id]`: remove the item in your hand, or by id
- `/mbundle list`
- `/mbundle reload`

Opening a bundle needs `mythicalbundle.use` (everyone by default).

## Adding items
Hold the item and run `/mbundle allow <note>`, or add it to `allowed-items` in `config.yml`
by its `nexo:id` (or `customitems:id`) and run `/mbundle reload`:

```yaml
allowed-items:
  mythical_soul: "Wither immunity"
```

Only add items whose effect works from the inventory, and the plugin that gives that effect
has to check bundles too (below).

## Making other plugins see bundled items
A bundle stores the ids of the items inside it as a comma separated string under the
`mythicalbundle:ids` tag. Where a plugin checks the inventory for an item, it also checks
that tag:

```java
NamespacedKey key = new NamespacedKey("mythicalbundle", "ids");
String ids = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
boolean inBundle = ids != null && List.of(ids.split(",")).contains("mythical_soul");
```

No dependency on this plugin is needed. With it as a dependency, `Bundles.has(player, id)`
does the same check over the whole inventory.

## Crafting
An optional recipe is in `config.yml` under `recipe`, off by default.
