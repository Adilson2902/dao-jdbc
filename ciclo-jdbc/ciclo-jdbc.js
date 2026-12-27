// Núcleo independente para uso local no navegador ou Node.js.
"use strict";
const laboratorio = (() => {
  const spec = {
    "id": "ciclo-jdbc",
    "example": "abrir\nobter\niniciar\npreparar lista\nconsultar lista\nfalha\nconfirmar\nreverter\nliberar lista\nfechar lista\nencerrar",
    "params": [
      [
        "mode",
        "Encerramento",
        "Estrito",
        [
          "Estrito",
          "Em cascata"
        ]
      ],
      [
        "cap",
        "Máx. comandos",
        3,
        1,
        100,
        1
      ]
    ],
    "measure": 3,
    "max": 200000
  };
  function check(ok, message) {
    if (!ok) throw new Error(message);
  }
  const round = n => Math.round((n + Number.EPSILON) * 100) / 100;
  const fold = s => String(s).normalize("NFD").replace(/[\u0300-\u036f]/g,"").toLowerCase();
  function number(x, min=-1e9, max=1e9, integer=false) {
    const text=String(x).trim().replace(",",".");
    const n=Number(text);
    check(/^[+-]?(?:\d+\.?\d*|\.\d+)$/.test(text) && n>=min && n<=max && (!integer || Number.isInteger(n)),
      "Informe "+(integer?"um inteiro":"um número")+" de "+min+" a "+max+".");
    return n;
  }
  function lines(input, limit=500) {
    const rows=input.split(/\r?\n/).map(x=>x.trim()).filter(Boolean);
    check(rows.length && rows.length<=limit, "Informe de 1 a "+limit+" linhas não vazias.");
    return rows;
  }

  function compute(input, p) {
    let open=false, tx=false, failed=false, errors=0, peak=0, reuse=0, commits=0, rollbacks=0;
    const statements=new Set(), results=new Set();
    function step(op,id) {
      if(op==="abrir" || op==="obter") {
        if(open && op==="abrir") return "Conexão já aberta";
        if(open) reuse++;
        open=true;
      } else if(!open) return "Sem conexão";
      else if(op==="iniciar") {
        if(tx) return "Transação já ativa";
        tx=true;
      } else if(op==="falha") {
        if(tx) failed=true;
        else return "Falha fora de transação";
      } else if(op==="confirmar" || op==="reverter") {
        if(!tx) return "Sem transação";
        if(op==="confirmar" && failed) return "Necessário reverter";
        if(op==="reverter") rollbacks++; else commits++;
        failed=false; tx=false;
      } else if(op==="encerrar") {
        if(tx) return "Transação pendente";
        if(statements.size && p.mode==="Estrito") return "Comandos abertos";
        results.clear(); statements.clear(); open=false;
      } else if(op==="preparar") {
        if(failed) return "Necessário reverter";
        if(statements.has(id)) return "Comando duplicado";
        if(statements.size>=p.cap) return "Limite atingido";
        statements.add(id);
      } else if(!statements.has(id)) return "Comando inexistente";
      else if(op==="consultar") {
        if(failed) return "Necessário reverter";
        if(results.has(id)) return "Resultado pendente";
        results.add(id);
      } else if(op==="liberar") {
        if(!results.delete(id)) return "Sem resultado";
      } else {
        if(results.has(id) && p.mode==="Estrito") return "Libere o resultado";
        results.delete(id); statements.delete(id);
      }
      return "OK";
    }
    const rows=lines(input).map((line,i)=>{
      check(/^(?:abrir|obter|iniciar|confirmar|reverter|falha|encerrar|(?:preparar|consultar|liberar|fechar) [A-Za-z0-9_-]{1,30})$/.test(line),"Evento inválido na linha "+(i+1)+".");
      const msg=step(...line.split(" "));
      if(msg!=="OK") errors++;
      peak=Math.max(peak,statements.size);
      return [i+1,line,msg,statements.size,results.size,open?"Aberta":"Fechada",failed?"Falhou":tx?"Ativa":"Livre"];
    });
    const pending=[...(open?["conexão"]:[]),...(tx?["transação"]:[]),...[...statements].map(x=>"comando "+x),...[...results].map(x=>"resultado "+x)];
    return {metrics:{"Pendências":pending.length,"Erros":errors,"Pico de comandos":peak,"Reusos":reuse,"Confirmações":commits,"Reversões":rollbacks},
      cols:["Passo","Operação","Diagnóstico","Comandos","Resultados","Conexão","Transação"],rows,
      note:pending.length?"Recursos em aberto. "+pending.join(", "):"Todos os recursos foram encerrados."};
  }

  function run(input=spec.example, options={}) {
    check(typeof input==="string" && input.trim().length>0 && input.length<=spec.max,
      "Informe dados de entrada dentro do limite indicado.");
    const p={};
    for (const [key,label,value,lo,hi,step] of spec.params) {
      const raw=options[key] ?? value;
      if (Array.isArray(lo)) {
        check(lo.includes(raw),"Escolha uma opção para "+label+".");
        p[key]=raw;
      } else if (typeof value==="number") {
        p[key]=number(raw,lo,hi,step===1);
      } else {
        p[key]=String(raw).trim();
        check(p[key].length<=100,"Reduza o campo "+label+".");
      }
    }
    const output=compute(input.trim(),p);
    check(output.rows.length && output.rows.length<=5000,"A análise deve produzir de 1 a 5000 linhas.");
    check(output.rows.every(row=>row.length===output.cols.length),"A tabela tem dimensões inconsistentes.");
    check([...Object.values(output.metrics), ...output.rows.flat()].every(v=>typeof v!=="number" || Number.isFinite(v)),
      "Os valores ultrapassaram a precisão disponível.");
    return output;
  }
  function csv(cols,rows) {
    const cell=v=>{
      let s=String(v);
      if(typeof v==="string" && /^[\s\uFEFF]*[=+@-]/u.test(s)) s="'"+s;
      return '"'+s.replaceAll('"','""')+'"';
    };
    return "\uFEFF"+[cols,...rows].map(row=>row.map(cell).join(";")).join("\r\n");
  }
  function select(rows,term="",column=-1,direction=1) {
    const wanted=fold(term.trim());
    const filtered=rows.filter(row=>row.some(value=>fold(value).includes(wanted)));
    if(column>=0) filtered.sort((a,b)=>direction * (typeof a[column]==="number" && typeof b[column]==="number"
      ? a[column]-b[column] : String(a[column]).localeCompare(String(b[column]),"pt-BR",{numeric:true})));
    return filtered;
  }
  return {spec,run,csv,select};
})();
if (typeof module !== "undefined") module.exports=laboratorio;
