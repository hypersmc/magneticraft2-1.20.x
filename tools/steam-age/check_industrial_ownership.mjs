#!/usr/bin/env node
// Read-only ownership audit for a staging export from export_steam_mesh.py.
// Usage: node tools/steam-age/check_industrial_ownership.mjs /path/to/staging
// This checks cell ownership and the staged file list, not model bake,
// selector registration, port alignment, collision, UVs or saved-world migration.
// Controller/inlet/output cells need explicit renderer ownership even when paid.
// Exit 1 for unowned/outside cells; exit 2 for malformed or incomplete inputs.
import { readFileSync, readdirSync } from "node:fs";
import { resolve, join } from "node:path";
import { fileURLToPath } from "node:url";

function classify(blueprint, required) {
  const {dimensions, layout, blocks} = blueprint.structure;
  const [width,height,depth] = dimensions;
  const all = [];
  for (let y=0;y<height;y++) {
    const layer=layout[`layer${y+1}`];
    if (!Array.isArray(layer)||layer.length!==depth) throw Error(`Bad layer ${y+1}`);
    for (let z=0;z<depth;z++) {
      if (!Array.isArray(layer[z])||layer[z].length!==width) throw Error(`Bad row ${y+1}/${z}`);
      for (let x=0;x<width;x++) {
        const symbol=layer[z][x], block=blocks[symbol];
        if (typeof block!=="string") throw Error(`Unknown symbol ${symbol}`);
        all.push({x,y,z,block});
      }
    }
  }
  const controllers=all.filter(p=>p.block==="magneticraft2:steam_engine");
  if (controllers.length!==1) throw Error("Expected one controller");
  const c=controllers[0],grid=new Map(all.map(p=>[[p.x-c.x,p.y-c.y,p.z-c.z].join(","),p.block]));
  const key=p=>{
    if (!Array.isArray(p)||p.length!==3||!p.every(Number.isSafeInteger)) throw Error(`Invalid cell: ${JSON.stringify(p)}`);
    return p.join(",");
  };
  const anchors=new Set();
  for (const p of blueprint.settings.render_air_anchors??[]) {
    const k=key(p);
    if (grid.get(k)!=="minecraft:air"||anchors.has(k)) throw Error(`Invalid/duplicate air anchor ${k}`);
    anchors.add(k);
  }
  const result={filler:[],controller:[],inlet:[],output:[],unowned:[],outside:[]},seen=new Set();
  for (const p of required) {
    const k=key(p);
    if (seen.has(k)) throw Error(`Duplicate required cell ${k}`);
    seen.add(k);
    const block=grid.get(k);
    const kind=block===undefined?"outside":
      block==="magneticraft2:steam_engine"?"controller":
      block==="magneticraft2:steam_engine_inlet"?"inlet":
      block==="magneticraft2:steam_engine_output"?"output":
      block==="minecraft:air"&&!anchors.has(k)?"unowned":"filler";
    result[kind].push(p);
  }
  return result;
}

function main() {
  if (process.argv.length!==3) throw Error("Usage: node tools/steam-age/check_industrial_ownership.mjs /path/to/staging");
  const repo=fileURLToPath(new URL("../../",import.meta.url));
  const staging=resolve(process.argv[2]);
  const read=p=>JSON.parse(readFileSync(p,"utf8"));
  const report=read(join(staging,"mesh_export_report.json"));
  const models=join(staging,"assets/magneticraft2/models/multiblock/steam_engine_industrial");
  let missing=0;
  for (const facing of ["south","east","north","west"]) {
    const info=report.facings[facing],required=info.required_render_cells;
    if (!Array.isArray(required)||required.length===0||required.length!==info.parts) throw Error("Invalid part count: "+facing);
    const blueprint=read(join(repo,"src/main/resources/data/magneticraft2/multiblocks","steam_engine_"+facing+".json"));
    const result=classify(blueprint,required);
    const expected=required.map(p=>"part_"+p.join("_")+".json").sort();
    const actual=readdirSync(join(models,facing),{withFileTypes:true})
      .filter(e=>e.isFile()&&e.name.endsWith(".json")).map(e=>e.name).sort();
    if (JSON.stringify(expected)!==JSON.stringify(actual)) throw Error("Staged mesh file list disagrees with report: "+facing);
    missing+=result.unowned.length+result.outside.length;
    console.log(JSON.stringify({facing,required:required.length,counts:Object.fromEntries(Object.entries(result).map(([k,v])=>[k,v.length])),
      missing:result.unowned,outside:result.outside,specialOwners:{controller:result.controller,inlet:result.inlet,output:result.output}},null,2));
  }
  console.log(missing?("BLOCKED: "+missing+" unowned/outside cells across four facings."):"Ownership coverage passes; special owners and runtime integration still require verification.");
  process.exitCode=missing?1:0;
}
try {main()} catch (error) {console.error(error.message);process.exitCode=2;}
