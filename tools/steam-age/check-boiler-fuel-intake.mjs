// Structural regression guard; not a Forge runtime test.
import { readFileSync } from 'node:fs';
import { strict as assert } from 'node:assert';
const root = new URL('../../', import.meta.url);
const read = p => readFileSync(new URL(p, root), 'utf8');
const warm = read('src/main/java/com/magneticraft2/common/systems/steam/BoilerWarmup.java');
const fire = read('src/main/java/com/magneticraft2/common/blockentity/stage/steam/BoilerFireboxBlockEntity.java');
const book = JSON.parse(read('src/main/resources/assets/magneticraft2/patchouli_books/world_of_magneticraft/en_us/entries/steamage.json'));
const checks = [
 [warm.includes('public static final int FUEL_QUEUE_LIMIT = 16;'), 'unchanged queue capacity'],
 [warm.includes('enqueueFuel(held, false)'), 'manual path shares enqueue'],
 [warm.includes('enqueueFuel(offered, simulate)'), 'automation path shares enqueue'],
 [warm.indexOf('if (accepted <= 0 || simulate) return accepted;') < warm.indexOf('ItemStack queued = offered.copy();') && warm.includes('if (accepted <= 0 || simulate) return accepted;'), 'simulation before queue mutation'],
 [warm.includes('if (!simulate) owner.setChanged();'), 'dirty only on real accepted insertion'],
 [warm.includes('ItemStack remainder = offered.copy();') && warm.includes('remainder.shrink(accepted);'), 'offered stack not mutated'],
 [warm.includes('BoilerFireboxInstallation.linkedFirebox(level, owner) != front'), 'reciprocal ownership'],
 [warm.includes('n.putInt("Version", 5);') && warm.includes('n.put("FuelQueue", queued);'), 'existing persistence'],
 [warm.includes('!stack.getCraftingRemainingItem().isEmpty()'), 'container fuel rejected'],
 [fire.includes('side == facing && fuelVessel() != null'), 'door only, unsided denied'],
 [fire.includes('server.hasChunkAt(worldPosition)') && fire.includes('server.getBlockEntity(worldPosition) != this'), 'loaded real front'],
 [fire.includes('BoilerFireboxInstallation.linkedFirebox(server, vessel) == this'), 'current reciprocal link'],
 [fire.includes('!assemblyId.equals(identity)'), 'stale assembly denied'],
 [fire.includes('vessel.warmup().insertFuel(BoilerFireboxBlockEntity.this, stack, simulate)'), 'no separate inventory'],
 [fire.includes('public boolean itemcape() { return false; }'), 'base inventory remains disabled'],
 [fire.includes('public void invalidateCaps()') && fire.includes('public void reviveCaps()') && fire.includes('formed = false;\n        fuelInput.invalidate();'), 'capability lifecycle'],
 [/extractItem\(int slot, int amount, boolean simulate\) \{\s*checkSlot\(slot\);\s*return ItemStack.EMPTY;/.test(fire), 'no extraction'],
 [book.pages.some(p => p.title === 'Automated fuel intake' && p.text.includes('OUTWARD door face')), 'book instructions']
];
for (const [pass, name] of checks) assert.ok(pass, name);
console.log('PASS: ' + checks.length + ' structural fuel-intake checks (runtime unverified)');
