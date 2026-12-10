import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ItemNexus {
    private String id;
    private String nombre;
    private List<String> insumos;
    private double precio;

    public ItemNexus() {
        this.insumos = new ArrayList<>();
    }

    public ItemNexus(String id, String nombre, List<String> insumos, double precio) {
        setId(id);
        setNombre(nombre);
        setInsumos(insumos);
        setPrecio(precio);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = (id != null && !id.isBlank()) ? id.trim() : "SIN-ID";
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = (nombre != null && !nombre.isBlank()) ? nombre.trim() : "Sin nombre";
    }

    public List<String> getInsumos() {
        return insumos;
    }

    public void setInsumos(List<String> insumos) {
        this.insumos = (insumos != null) ? insumos : new ArrayList<>();
    }

    public double getPrecio() {
        return precio;
    }

    public void setPrecio(double precio) {
        this.precio = Math.max(0.0, precio);
    }

    public void mostrarEnConsola() {
        System.out.println("ID: " + id);
        System.out.println("Nombre: " + nombre);
        System.out.println("Insumos: " + String.join(", ", insumos));
        System.out.printf("Precio: $%.2f%n", precio);
        System.out.println("----------------------------------------");
    }

    public static List<ItemNexus> leerYMostrarJson(String rutaArchivo) {
        List<ItemNexus> items = new ArrayList<>();

        try {
            String contenido = Files.readString(Path.of(rutaArchivo), StandardCharsets.UTF_8);

            Pattern patronObjeto = Pattern.compile("\\{([^{}]*(?:\\{[^{}]*\\}[^{}]*)*)\\}");
            Matcher matcherObjeto = patronObjeto.matcher(contenido);

            while (matcherObjeto.find()) {
                String bloque = matcherObjeto.group(1);

                String id = extraerTexto(bloque, "id");
                String nombre = extraerTexto(bloque, "nombre");
                List<String> insumos = extraerArregloTexto(bloque, "insumos");
                double precio = extraerNumero(bloque, "precio");

                ItemNexus item = new ItemNexus(id, nombre, insumos, precio);
                items.add(item);
                item.mostrarEnConsola();
            }

            System.out.println("Total de registros leídos desde JSON: " + items.size());
        } catch (IOException e) {
            System.out.println("Error al leer el archivo JSON '" + rutaArchivo + "': " + e.getMessage());
        }

        return items;
    }

    private static String extraerTexto(String bloque, String clave) {
        Pattern p = Pattern.compile("\"" + Pattern.quote(clave) + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher m = p.matcher(bloque);
        return m.find() ? desescaparTexto(m.group(1)) : "";
    }

    private static double extraerNumero(String bloque, String clave) {
        Pattern p = Pattern.compile("\"" + Pattern.quote(clave) + "\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");
        Matcher m = p.matcher(bloque);
        if (m.find()) {
            try {
                return Double.parseDouble(m.group(1));
            } catch (NumberFormatException ignored) {
                return 0.0;
            }
        }
        return 0.0;
    }

    private static List<String> extraerArregloTexto(String bloque, String clave) {
        List<String> resultado = new ArrayList<>();
        Pattern pArreglo = Pattern.compile("\"" + Pattern.quote(clave) + "\"\\s*:\\s*\\[([^\\]]*)\\]");
        Matcher mArreglo = pArreglo.matcher(bloque);

        if (mArreglo.find()) {
            String elementos = mArreglo.group(1);
            Pattern pElemento = Pattern.compile("\"([^\"]*)\"");
            Matcher mElemento = pElemento.matcher(elementos);
            while (mElemento.find()) {
                resultado.add(desescaparTexto(mElemento.group(1)));
            }
        }
        return resultado;
    }

    private static String desescaparTexto(String texto) {
        return texto
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t");
    }

    public static void main(String[] args) {
        leerYMostrarJson("nexus_item.json");
    }
}