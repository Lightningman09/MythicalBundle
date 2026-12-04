# MythicalBundle

A bundle for passive items like the Mythical Soul and Mythical Feather. Their effects keep
working while they're inside, so they don't take up inventory slots. Right-click to open.
One of each item fits.

## Commands
- `/mbundle give <player> [amount]`
- `/mbundle reload`

Both need `mythicalbundle.admin`. Opening a bundle needs `mythicalbundle.use` (everyone by default).

## Adding an item
Add its `nexo:id` (or `customitems:id`) to `allowed-items` in `config.yml` and run `/mbundle reload`.

The plugin that gives the item its effect also has to check bundles. A bundle keeps the ids of
what's inside in the `mythicalbundle:ids` tag, comma separated:

```java
NamespacedKey key = new NamespacedKey("mythicalbundle", "ids");
String ids = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
boolean inBundle = ids != null && List.of(ids.split(",")).contains("mythical_soul");
```
