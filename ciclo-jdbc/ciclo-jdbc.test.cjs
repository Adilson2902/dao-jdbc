const { test } = require("node:test");
const assert = require("node:assert/strict");
const { run, spec, csv, select } = require("./ciclo-jdbc.js");

test("cenário inicial e exportação do recorte", () => {
  const data=run();
  assert.equal(Object.keys(data.metrics).length,6);
  assert.ok(data.rows.some(row=>typeof row[spec.measure]==="number"));
  const original=structuredClone(data.rows);
  const sorted=select(data.rows,"",0,-1);
  assert.deepEqual(data.rows,original);
  assert.equal(sorted.length,original.length);
  assert.ok(csv(data.cols,sorted).startsWith("\uFEFF"));
  assert.match(csv(["A"],[["=teste"]]), /'=teste/);
  assert.deepEqual(select([["Árvore"],["Lago"]],"arvo"),[["Árvore"]]);
  assert.throws(()=>run(""));
});
test("falha bloqueia confirmação até a reversão",()=>{
  const m=run().metrics;
  assert.equal(m.Erros,1);assert.equal(m["Reversões"],1);
  assert.equal(m["Pendências"],0);
});
test("encerramento estrito e em cascata",()=>{
  const events="obter\npreparar a\nconsultar a\nencerrar";
  assert.equal(run(events).metrics["Pendências"],3);
  assert.equal(run(events,{mode:"Em cascata"}).metrics["Pendências"],0);
  assert.throws(()=>run("abrir adicional"));
});
