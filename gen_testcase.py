from docx import Document
from docx.shared import Inches, Pt, Cm, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn, nsdecls
from docx.oxml import parse_xml
import os

doc = Document()

# Config página
for section in doc.sections:
    section.page_width = Cm(21.0)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(2.54)
    section.bottom_margin = Cm(2.54)
    section.left_margin = Cm(2.54)
    section.right_margin = Cm(2.54)

# Estilo normal
style = doc.styles['Normal']
font = style.font
font.name = 'Calibri'
font.size = Pt(11)
font.color.rgb = RGBColor(0x33, 0x33, 0x33)
style.paragraph_format.space_after = Pt(6)
style.paragraph_format.line_spacing = 1.15

# Encabezado
p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = p.add_run('UNIVERSIDAD TECNOLÓGICA DEL PERÚ')
run.bold = True
run.font.size = Pt(14)
run.font.color.rgb = RGBColor(0x1B, 0x3A, 0x5C)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = p.add_run('Escuela Profesional de Ingeniería de Sistemas')
run.font.size = Pt(11)
run.font.color.rgb = RGBColor(0x1B, 0x3A, 0x5C)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = p.add_run('─' * 80)
run.font.color.rgb = RGBColor(0x1B, 0x3A, 0x5C)
run.font.size = Pt(8)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = p.add_run('PLANTILLA DE DOCUMENTACIÓN DE CASOS DE PRUEBA PARA TESTING')
run.bold = True
run.font.size = Pt(13)
run.font.color.rgb = RGBColor(0x1B, 0x3A, 0x5C)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = p.add_run('Curso Integrador I: Sistemas - Software')
run.font.size = Pt(11)
run.font.color.rgb = RGBColor(0x55, 0x55, 0x55)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = p.add_run('Proyecto: FarmaMed — Sistema de Gestión Hospitalaria para Control de Caducidad, Inventario y Dispensación')
run.bold = True
run.font.size = Pt(11)
run.font.color.rgb = RGBColor(0x1B, 0x3A, 0x5C)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = p.add_run('Empresa: Hospital Santa María del Socorro – Ica (Cat. II-1)')
run.font.size = Pt(10)
run.font.color.rgb = RGBColor(0x55, 0x55, 0x55)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = p.add_run('Tecnología: Java MVC + PostgreSQL + Angular Material')
run.font.size = Pt(10)
run.font.color.rgb = RGBColor(0x55, 0x55, 0x55)

doc.add_paragraph()

# Sección 1
h = doc.add_heading('1. Descripción General del Sistema', level=1)
for run in h.runs:
    run.font.color.rgb = RGBColor(0x1B, 0x3A, 0x5C)
    run.font.size = Pt(14)

p = doc.add_paragraph()
run = p.add_run('📌 ')
run.font.size = Pt(11)
run = p.add_run('En esta sección se presenta la descripción ejecutiva del sistema. Abarca propósito, alcance, público objetivo y propuesta de valor.')
run.font.size = Pt(11)
run.font.italic = True
run.font.color.rgb = RGBColor(0x66, 0x66, 0x66)

doc.add_paragraph()

p = doc.add_paragraph()
run = p.add_run('FarmaMed ')
run.bold = True
run = p.add_run('es un sistema de gestión hospitalaria para control de caducidad, inventario y dispensación en el Hospital Santa María del Socorro (Ica). Resuelve: (1) falta de medicamentos en guardia/quirófano, (2) pérdidas por vencimiento sin aviso, (3) errores en entrega.')

p = doc.add_paragraph()
run = p.add_run('Implementa 5 módulos APF1: ')
run.bold = True
run = p.add_run('(1) Inventario por lotes con trazabilidad, (2) Dispensación POS con FEFO automático, (3) Alertas en pantalla (campanita/panel), (4) Dashboard y reportes PDF/Excel, (5) Seguridad y auditoría con 4 roles (Jefe, Técnico, Logística, Admin TI).')

p = doc.add_paragraph()
run = p.add_run('Regla central RN02: ')
run.bold = True
run = p.add_run('sistema selecciona automáticamente lote vigente con vencimiento más próximo (FEFO). Excepción FEFO solo con autorización Jefe, motivo y auditoría. Lotes vencidos/baja nunca se dispensan (RN03).')

doc.add_paragraph()

# Sección 2
h = doc.add_heading('2. Descripción de Funcionalidades a Evaluar', level=1)
for run in h.runs:
    run.font.color.rgb = RGBColor(0x1B, 0x3A, 0x5C)
    run.font.size = Pt(14)

p = doc.add_paragraph()
run = p.add_run('📌 ')
run.font.size = Pt(11)
run = p.add_run('Funcionalidad sujeta a prueba: M04 Dispensación con FEFO automático.')
run.font.size = Pt(11)
run.font.italic = True
run.font.color.rgb = RGBColor(0x66, 0x66, 0x66)

doc.add_paragraph()

h2 = doc.add_heading('2.1 M04 – Dispensación: Aplicar FEFO (RF-04, RF-06, RN02)', level=2)
for run in h2.runs:
    run.font.color.rgb = RGBColor(0x1B, 0x3A, 0x5C)
    run.font.size = Pt(12)

p = doc.add_paragraph()
run = p.add_run('Objetivo: ')
run.bold = True
run = p.add_run('Gestionar entrega de medicamentos con FEFO, registrar recetas (ASEGURADO/PARTICULAR), selección automática de lote, ticket interno, actualización inventario tiempo real.')

p = doc.add_paragraph()
run = p.add_run('Reglas de negocio aplicables:')

rules = [
    ('RN02', 'FEFO automático. Excepción solo Jefe con motivo y auditoría.'),
    ('RN03', 'Vencidos/baja bloqueados. Mensaje + alerta "Vencido bloqueado".'),
    ('RN05.0', 'Sin receta no hay atención. 1 Receta = 1 Dispensación. ASEGURADO/PARTICULAR.'),
    ('RN08', 'Técnico dispensa; Jefe autoriza excepción; Admin no dispensa.'),
    ('RN09', 'Stock nunca negativo. Transacciones ACID, 20 usuarios, <2seg.'),
]
for rn, desc in rules:
    p = doc.add_paragraph(style='List Bullet')
    run = p.add_run(f'{rn}: ')
    run.bold = True
    p.add_run(desc)

p = doc.add_paragraph()
run = p.add_run('Validaciones: ')
run.bold = True
p.add_run('Cantidad > 0, receta válida/no usada (1:1), lote vigente, stock suficiente. Fallo = operación cancelada + mensaje.')

doc.add_paragraph()

# Sección 3
h = doc.add_heading('3. Caso de Prueba y Evidencia', level=1)
for run in h.runs:
    run.font.color.rgb = RGBColor(0x1B, 0x3A, 0x5C)
    run.font.size = Pt(14)

p = doc.add_paragraph()
run = p.add_run('📌 ')
run.font.size = Pt(11)
run = p.add_run('Cada Caso de Prueba se documenta con su tabla. Adjunte captura en área de Evidencia.')
run.font.size = Pt(11)
run.font.italic = True
run.font.color.rgb = RGBColor(0x66, 0x66, 0x66)

doc.add_paragraph()

h2 = doc.add_heading('3.1 TC-013: Dispensación aplica FEFO automático', level=2)
for run in h2.runs:
    run.font.color.rgb = RGBColor(0x1B, 0x3A, 0x5C)
    run.font.size = Pt(12)

p = doc.add_paragraph()
p.add_run('Valida selección automática de lote con vencimiento más próximo (FEFO), descuento stock correcto, ticket interno y auditoría.')

doc.add_paragraph()

# TABLA
table = doc.add_table(rows=13, cols=2, style='Table Grid')
table.alignment = WD_TABLE_ALIGNMENT.CENTER

test_data = [
    ('ID', 'TC-013'),
    ('Título', 'Dispensación aplica FEFO automático'),
    ('Módulo', 'M04 – Dispensación'),
    ('RF Relacionado', 'RF-04 (Aplicar FEFO), RF-06 (Registrar Dispensación)'),
    ('RN Relacionada', 'RN02 (FEFO), RN03 (Bloqueo vencidos), RN05.0 (Receta 1:1), RN08 (Roles), RN09 (ACID stock)'),
    ('Actor', 'Técnico de Farmacia'),
    ('Precondiciones', '1. Usuario autenticado como Técnico de Farmacia\n2. Medicamento "Paracetamol 500mg" (código: PARA-500) con 2 lotes vigentes:\n   • Lote A-001: venc 15/10/2026, stock 50\n   • Lote A-002: venc 20/12/2026, stock 30\n3. Receta ASEGURADO: REC-2026-00123, paciente DNI 12345678, Dr. Pérez'),
    ('Pasos de Prueba', '1. Login como Técnico (tecnico1 / TECH2024)\n2. Acceder módulo Dispensación\n3. Referenciar receta: REC-2026-00123\n4. Seleccionar: Paracetamol 500mg (PARA-500)\n5. Ingresar cantidad: 40\n6. Confirmar dispensación\n7. Verificar detalle generado\n8. Verificar ticket interno\n9. Consultar inventario actualizado'),
    ('Datos de Prueba', '• Usuario: tecnico1 / TECH2024 (TECNICO_FARMACIA)\n• Medicamento: Paracetamol 500mg (PARA-500)\n• Lote A-001: venc 15/10/2026, stock 50 (FEFO)\n• Lote A-002: venc 20/12/2026, stock 30\n• Receta: REC-2026-00123 (ASEGURADO, DNI 12345678, Dr. Pérez)\n• Cantidad: 40'),
    ('Resultado Esperado', '1. Sistema selecciona A-001 (venc más próximo 15/10/2026)\n2. Descuenta 40 de A-001 → stock 10\n3. A-002 intacto (stock 30)\n4. Ticket: TI-000001\n5. Auditoría: DISPENSACION, CREAR, tecnico1, fecha/hora\n6. Stock total actualizado (40 disp: 10+30)\n7. Sin autorización (lote VERDE/ÁMBAR)\n8. Mensaje: "Dispensación registrada correctamente"'),
    ('Resultado Real', '[ Pendiente ejecución ]'),
    ('Estado', '[ Pass / Fail / Blocked ]'),
    ('Evidencia', ''),
]

for i, (label, value) in enumerate(test_data):
    row = table.rows[i]
    row.cells[0].width = Cm(4.5)
    row.cells[1].width = Cm(13.5)
    
    # Label
    cell_label = row.cells[0]
    cell_label.text = ''
    p = cell_label.paragraphs[0]
    run = p.add_run(label)
    run.bold = True
    run.font.size = Pt(10)
    run.font.color.rgb = RGBColor(0x1B, 0x3A, 0x5C)
    # Sombreado
    shading = parse_xml(f'<w:shd {nsdecls("w")} w:fill="E8F0FE"/>')
    cell_label._tc.get_or_add_tcPr().append(shading)
    
    # Value
    cell_value = row.cells[1]
    cell_value.text = ''
    p = cell_value.paragraphs[0]
    run = p.add_run(value)
    run.font.size = Pt(10)

# EVIDENCIA - merge y placeholder
evidence_row = table.rows[12]
evidence_row.cells[0].merge(evidence_row.cells[1])
merged_cell = evidence_row.cells[0]
merged_cell.text = ''

p = merged_cell.paragraphs[0]
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
p.space_before = Pt(20)
p.space_after = Pt(20)

run = p.add_run('[ INSERTAR CAPTURA DE PANTALLA DE EVIDENCIA AQUÍ ]')
run.font.size = Pt(12)
run.font.color.rgb = RGBColor(0x99, 0x99, 0x99)
run.italic = True

# Borde punteado
tc = merged_cell._tc
tcPr = tc.get_or_add_tcPr()
borders = parse_xml(
    f'<w:tcBorders {nsdecls("w")}>'
    '  <w:top w:val="dashed" w:sz="4" w:space="1" w:color="999999"/>'
    '  <w:left w:val="dashed" w:sz="4" w:space="1" w:color="999999"/>'
    '  <w:bottom w:val="dashed" w:sz="4" w:space="1" w:color="999999"/>'
    '  <w:right w:val="dashed" w:sz="4" w:space="1" w:color="999999"/>'
    '</w:tcBorders>'
)
tcPr.append(borders)

# Altura mínima
tr = evidence_row._tr
trPr = tr.get_or_add_trPr()
trHeight = parse_xml(f'<w:trHeight {nsdecls("w")} w:val="3000" w:hRule="atLeast"/>')
trPr.append(trHeight)

# Pie
doc.add_paragraph()
p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = p.add_run('─' * 80)
run.font.color.rgb = RGBColor(0xCC, 0xCC, 0xCC)
run.font.size = Pt(8)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = p.add_run('FarmaMed — Sistema de Gestión Hospitalaria | Hospital Santa María del Socorro')
run.font.size = Pt(9)
run.font.color.rgb = RGBColor(0x99, 0x99, 0x99)

p = doc.add_paragraph()
p.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = p.add_run('Documento de uso interno — Confidencial')
run.font.size = Pt(9)
run.font.color.rgb = RGBColor(0x99, 0x99, 0x99)
run.italic = True

# Guardar
desktop = os.path.join(os.path.expanduser('~'), 'OneDrive', 'Desktop')
output_path = os.path.join(desktop, 'Caso_Prueba_FarmaMed_FEFO.docx')
doc.save(output_path)
print(f'OK: {output_path}')