package com.christopherluc.ffxivnodetimer.model;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.core.os.ParcelCompat;
import androidx.databinding.ObservableBoolean;

public class NodeItem implements Parcelable {
    public static final Creator<NodeItem> CREATOR = new Creator<>() {
        @Override
        public NodeItem createFromParcel(Parcel in) {
            return new NodeItem(in);
        }

        @Override
        public NodeItem[] newArray(int size) {
            return new NodeItem[size];
        }
    };
    public int id;
    public String time;
    public String name;
    public int slot;
    public String zone;
    public String coord;
    public ObservableBoolean timerEnabled = new ObservableBoolean(false);

    public NodeItem() {

    }

    public NodeItem(int id, String time, String name, int slot, String zone, String coord) {
        this.id = id;
        this.time = time;
        this.name = name;
        this.slot = slot;
        this.zone = zone;
        this.coord = coord;
    }


    public NodeItem(int id, String time, String name, int slot, String zone, String coord, boolean timerEnabled) {
        this.id = id;
        this.time = time;
        this.name = name;
        this.slot = slot;
        this.zone = zone;
        this.coord = coord;
        this.timerEnabled = new ObservableBoolean(timerEnabled);
    }

    protected NodeItem(Parcel in) {
        id = in.readInt();
        time = in.readString();
        name = in.readString();
        slot = in.readInt();
        zone = in.readString();
        coord = in.readString();
        ObservableBoolean enabled = ParcelCompat.readParcelable(
                in,
                ObservableBoolean.class.getClassLoader(),
                ObservableBoolean.class
        );
        timerEnabled = enabled != null ? enabled : new ObservableBoolean(false);
    }

    public String getFormattedZoneCoord() {
        return zone + ": " + coord;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel parcel, int i) {
        parcel.writeInt(id);
        parcel.writeString(time);
        parcel.writeString(name);
        parcel.writeInt(slot);
        parcel.writeString(zone);
        parcel.writeString(coord);
        parcel.writeParcelable(timerEnabled, i);
    }
}
