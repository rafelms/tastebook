package br.com.tastebook.localidades;

public record CityInfo(int id, String name, String state) {

    public static final int IBGE_CODE_MIN = 1_000_000;
    public static final int IBGE_CODE_MAX = 9_999_999;

}
